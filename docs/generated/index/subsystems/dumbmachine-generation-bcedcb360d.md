<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation

## Symbols

- [dumbmachine::generation::ChatFixture](../symbols/dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md) (class, 6 members) — [src/main/java/dumbmachine/generation/ChatFixture.java](../../../../src/main/java/dumbmachine/generation/ChatFixture.java)
  - Clearly labeled hand-authored chat grammar for the integrated Chat view (spec §7, Gate F). Built entirely on the ONE fragment/color/rule machine: exact literal me
...\[excerpt omitted\]...
 replies are real common completions, never a predefined answer map. No provider configuration, no English-only logic, no new engine.
  - Members: ChatFixture, Chat, install, lit, slot, rule
- [dumbmachine::generation::ChatStore](../symbols/dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md) (class, 23 members) — [src/main/java/dumbmachine/generation/ChatStore.java](../../../../src/main/java/dumbmachine/generation/ChatStore.java)
  - Gate F2 — durable conversations for the real Chat view. Persists every user contribution even when a reply is unavailable, fails or is cancelled, and accepted gen
...\[excerpt omitted\]...
 The transcript is reconstructed as the exact boundary-delimited material ( USER: …\\nASSISTANT: …\\n ) from stored contribution texts.
  - Members: ChatStore, LiveSource, Conversation, Message, createConversation, conversations, conversation, setFollowLatest, touch, appendUser, appendAssistant, resolveUser, m
...\[excerpt omitted\]...
terializeLiveAsMessages, liveMessageIds, recordFeedback, feedbackEvidence, transcriptMaterial, suffixPrefix, nextOrd, liveSource, sha
- [dumbmachine::generation::DemoGrammar](../symbols/dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md) (class, 3 members) — [src/main/java/dumbmachine/generation/DemoGrammar.java](../../../../src/main/java/dumbmachine/generation/DemoGrammar.java)
  - Members: DemoGrammar, Demo, install
- [dumbmachine::generation::Generator](../symbols/dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md) (class, 10 members) — [src/main/java/dumbmachine/generation/Generator.java](../../../../src/main/java/dumbmachine/generation/Generator.java)
  - Members: c, Request, Output, Result, Generator, generate, Node, recordRaw, collect
- [dumbmachine::generation::Mechanics](../symbols/dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md) (class, 39 members) — [src/main/java/dumbmachine/generation/Mechanics.java](../../../../src/main/java/dumbmachine/generation/Mechanics.java)
  - Recognition and completion: the two other directions of the ONE fragment/color/rule machine (spec §4). The same canonical CompositionRule elements, the same versi
...\[excerpt omitted\]...
ation distinct throughout. These queries are read-only: recognizing or completing never writes fragments, derivations or memberships.
  - Members: c, STATUS\_VERIFIED, STATUS\_HYPOTHESIS, STATUS\_IMPOSSIBLE, STATUS\_INSUFFICIENTLY\_BOUNDED, STATUS\_NONE, STATUS\_SUPPORTED, STATUS\_CANCELLED, Mechanics, Bounds, Parse
...\[excerpt omitted\]...
ompleteInternal, Span, FragInfo, Reservoir, loadReservoir, Tree, SlotBind, Route, dfsRoute, pushLiteralRoute, buildCompletion, derive
- [dumbmachine::generation::Prose](../symbols/dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md) (class, 5 members) — [src/main/java/dumbmachine/generation/Prose.java](../../../../src/main/java/dumbmachine/generation/Prose.java)
  - Prose layout for the simple Generate screen: the machine's generated surfaces (one "sentence" each) are divided into paragraphs of 5–9 sentences separated by blan
...\[excerpt omitted\]...
undersized trailing paragraphs when possible. Pure string logic (no JavaFX) so it is fully testable headlessly on the core classpath.
  - Members: MIN\_PARAGRAPH, MAX\_PARAGRAPH, Prose, paragraphSizes, layout
- [dumbmachine::generation::RuleBank](../symbols/dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md) (class, 3 members) — [src/main/java/dumbmachine/generation/RuleBank.java](../../../../src/main/java/dumbmachine/generation/RuleBank.java)
  - Parses the executable rules of a sealed version into one ordered bank. Generation, recognition and completion all read the SAME rule representation from the SAME 
...\[excerpt omitted\]...
quence text are sealed typed-era artifacts from the retired engine and remain readable but are not executable on the unified surface.
  - Members: Bank, RuleBank, load
- [dumbmachine::generation::SentenceGenerator](../symbols/dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md) (class, 13 members) — [src/main/java/dumbmachine/generation/SentenceGenerator.java](../../../../src/main/java/dumbmachine/generation/SentenceGenerator.java)
  - Sentence-level generation (plan Section 7, mandate Section 6). The simple Generate screen must produce bona fide complete corpus-derived sentence compositions fro
...\[excerpt omitted\]...
ed INFERRED slots) honestly. Bounded, local, zero oracle calls; honest shortfall when the grammar cannot produce the requested count.
  - Members: TERMINAL, TERMINAL\_CHARS, c, SentenceGenerator, SentenceColor, sentenceColor, minSentenceTokens, Request, Output, Result, generate, endsTerminal, tokenizeCount
- [dumbmachine::generation::SourceExport](../symbols/dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md) (class, 7 members) — [src/main/java/dumbmachine/generation/SourceExport.java](../../../../src/main/java/dumbmachine/generation/SourceExport.java)
  - Exact source output for the common machine (spec §6, Gate E): a generated surface is exported only from its persisted derivation — position-keyed children rebuilt
...\[excerpt omitted\]...
 or a manifest. The exported bytes must equal the generated surface byte-for-byte, or the export fails instead of silently diverging.
  - Members: CLASS\_NAME, SAFE\_NAME, SourceExport, reconstruct, fileName, write

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)
- [Responsive UI Smoke Test Documentation](../../../ratchet/RESPONSIVE_UI_SMOKE.md)

## SQL object mentions

- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md)
- [archive\_messages](../database/archive-messages-f697724781.md)
- [artifacts](../database/artifacts-0f50505ce2.md)
- [chat\_feedback](../database/chat-feedback-c761f26eb6.md)
- [chat\_messages](../database/chat-messages-5346bab86a.md)
- [colors](../database/colors-5f40adcebb.md)
- [conversations](../database/conversations-5c0dc93918.md)
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md)
- [derivation\_children](../database/derivation-children-955f43fdd8.md)
- [derivations](../database/derivations-4008117351.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [productions](../database/productions-1754e706ee.md)
- [queries](../database/queries-07193df400.md)
- [sentences](../database/sentences-523411ab0c.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java)
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java)
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java)
- [src/test/java/dumbmachine/GenerateProseTest.java](../../../../src/test/java/dumbmachine/GenerateProseTest.java)
- [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
