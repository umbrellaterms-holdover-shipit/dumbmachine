<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::SentenceGenerator

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/SentenceGenerator.java](../../../../src/main/java/dumbmachine/generation/SentenceGenerator.java) (snapshot line 18)

Sentence-level generation (plan Section 7, mandate Section 6). The simple Generate screen must produce bona fide complete corpus-derived sentence compositions fro
...\[excerpt omitted\]...
ed INFERRED slots) honestly. Bounded, local, zero oracle calls; honest shortfall when the grammar cannot produce the requested count.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_sentence\_generator.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_sentence_generator.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 11
- [productions](../database/productions-1754e706ee.md) — source line 27
- [sentences](../database/sentences-523411ab0c.md) — source line 108

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java) — line 49

## Members

- final String dumbmachine.generation.SentenceGenerator.TERMINAL — snapshot line 19
- final char \[\] dumbmachine.generation.SentenceGenerator.TERMINAL\_CHARS — snapshot line 20
  - Referenced by: [dumbmachine.generation.SentenceGenerator.endsTerminal](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- final Connection dumbmachine.generation.SentenceGenerator.c — snapshot line 22
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.minSentenceTokens](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.sentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.SentenceGenerator](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- dumbmachine.generation.SentenceGenerator.SentenceGenerator(Connection c) — snapshot line 23
  - References: [dumbmachine.generation.SentenceGenerator.c](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md)
- record dumbmachine.generation.SentenceGenerator.SentenceColor(long color, List\< String \> terminalMaterials, boolean capitalize) — snapshot line 25
  - Referenced by: [dumbmachine.generation.SentenceGenerator.sentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- Optional\< SentenceColor \> dumbmachine.generation.SentenceGenerator.sentenceColor(long version) — snapshot line 32
  - Identify the sentence color(s) of a sealed version from its COMPOSE productions. A production contributes a terminal-punctuation material when its literal element
...\[excerpt omitted\]...
ation is required when the version carries at least one such sentence production whose first literal begins with an uppercase letter.
  - References: [dumbmachine.generation.SentenceGenerator.c](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.endsTerminal](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.generation.SentenceGenerator.SentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- int dumbmachine.generation.SentenceGenerator.minSentenceTokens(long version) — snapshot line 54
  - Smallest complete-sentence token length among the version's terminal productions (the minTokens floor for the sentence path). Returns -1 when no sentence color exists.
  - References: [dumbmachine.generation.SentenceGenerator.c](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.endsTerminal](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.generation.SentenceGenerator.tokenizeCount](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- record dumbmachine.generation.SentenceGenerator.Request(long version, long seed, int pool, int count, Duration timeout) — snapshot line 70
  - References: [dumbmachine.generation.SentenceGenerator.Request](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md), [dumbmachine.generation.SentenceGenerator.Request](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- record dumbmachine.generation.SentenceGenerator.Output(String surface, long fragment, long derivation, int observedSlots, int predictedSlots, String trace) — snapshot line 76
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- record dumbmachine.generation.SentenceGenerator.Result(List\< Output \> outputs, long firings, int candidates, int uniqueSurfaces, boolean truncated, int requested, int produced, String status) — snapshot line 77
  - References: [dumbmachine.generation.SentenceGenerator.Result](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md), [dumbmachine.generation.SentenceGenerator.Result](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- Result dumbmachine.generation.SentenceGenerator.generate(Request req) — snapshot line 84
  - Run the sentence path: target the sentence color, admit only complete compositions ending in the learned terminal punctuation (capitalized when required), never bare seeds, carry slot basis, and report honest shortfall/repeats. Zero oracle calls.
  - References: [dumbmachine.generation.SentenceGenerator.c](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.endsTerminal](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.SentenceGenerator.minSentenceTokens](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.Output](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.SentenceGenerator.Request](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.Result](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.sentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- static boolean dumbmachine.generation.SentenceGenerator.endsTerminal(String s) — snapshot line 113
  - References: [dumbmachine.generation.SentenceGenerator.TERMINAL\_CHARS](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.minSentenceTokens](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.sentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
- static int dumbmachine.generation.SentenceGenerator.tokenizeCount(String m) — snapshot line 119
  - Referenced by: [dumbmachine.generation.SentenceGenerator.minSentenceTokens](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
