<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::Prose

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/Prose.java](../../../../src/main/java/dumbmachine/generation/Prose.java) (snapshot line 11)

Prose layout for the simple Generate screen: the machine's generated surfaces (one "sentence" each) are divided into paragraphs of 5–9 sentences separated by blan
...\[excerpt omitted\]...
undersized trailing paragraphs when possible. Pure string logic (no JavaFX) so it is fully testable headlessly on the core classpath.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_prose.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_prose.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 8

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/GenerateProseTest.java](../../../../src/test/java/dumbmachine/GenerateProseTest.java) — line 3
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java) — line 4

## Members

- final int dumbmachine.generation.Prose.MIN\_PARAGRAPH — snapshot line 13
  - Referenced by: [dumbmachine.GenerateProseTest.main](dumbmachine-GenerateProseTest-classdumbmachine-1-1-generate-prose-test-b748559fe2.md), [dumbmachine.generation.Prose.paragraphSizes](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md)
- final int dumbmachine.generation.Prose.MAX\_PARAGRAPH — snapshot line 13
  - Referenced by: [dumbmachine.GenerateProseTest.main](dumbmachine-GenerateProseTest-classdumbmachine-1-1-generate-prose-test-b748559fe2.md), [dumbmachine.generation.Prose.paragraphSizes](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md)
- dumbmachine.generation.Prose.Prose() — snapshot line 12
- static List\< Integer \> dumbmachine.generation.Prose.paragraphSizes(int total, Random rnd) — snapshot line 18
  - Random paragraph sizes summing exactly to total , each in \[5,9\]. Every total \>= 5 is expressible as parts in \[5,9\] (5 and 6 are coprime), so this never leaves a 1–4 sentence tail unless the whole request itself is \< 5. Deterministic for a given seed.
  - References: [dumbmachine.generation.Prose.MAX\_PARAGRAPH](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md), [dumbmachine.generation.Prose.MIN\_PARAGRAPH](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md)
  - Referenced by: [dumbmachine.generation.Prose.layout](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md), [dumbmachine.GenerateProseTest.main](dumbmachine-GenerateProseTest-classdumbmachine-1-1-generate-prose-test-b748559fe2.md)
- static String dumbmachine.generation.Prose.layout(List\< String \> sentences, Random rnd) — snapshot line 36
  - Assemble sentences into paragraph-formatted prose: within a paragraph sentences are joined by a single space; paragraphs are separated by a blank line. Consumes exactly sentences.size() surfaces, one per paragraph slot, in order.
  - References: [dumbmachine.generation.Prose.paragraphSizes](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md)
  - Referenced by: [dumbmachine.GenerateProseTest.main](dumbmachine-GenerateProseTest-classdumbmachine-1-1-generate-prose-test-b748559fe2.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md)
