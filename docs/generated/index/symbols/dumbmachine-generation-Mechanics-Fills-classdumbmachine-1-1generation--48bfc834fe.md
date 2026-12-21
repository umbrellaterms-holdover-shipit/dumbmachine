<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::Mechanics::Fills

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/Mechanics.java](../../../../src/main/java/dumbmachine/generation/Mechanics.java) (snapshot line 462)

Bounded read-only derive machinery for completion fills: stored VALID memberships plus rule compositions assembled from the same CLIPS-worker candidates generation uses.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_mechanics\_1\_1\_fills.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_mechanics_1_1_fills.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 13
- [queries](../database/queries-07193df400.md) — source line 15
- [fragments](../database/fragments-d1525eb2d2.md) — source line 16
- [derivations](../database/derivations-4008117351.md) — source line 16
- [productions](../database/productions-1754e706ee.md) — source line 78
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 100
- [colors](../database/colors-5f40adcebb.md) — source line 156
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 213
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 418

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java) — line 6
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 7
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java) — line 7
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java) — line 6
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 6
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 7
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) — line 5

## Members

- final RuleBank.Bank dumbmachine.generation.Mechanics.Fills.bank — snapshot line 463
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.Fills](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final List\<CompositionRule\> dumbmachine.generation.Mechanics.Fills.executable — snapshot line 464
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.Fills](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final Reservoir dumbmachine.generation.Mechanics.Fills.reservoir — snapshot line 465
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.Fills](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final Bounds dumbmachine.generation.Mechanics.Fills.bounds — snapshot line 466
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.Fills](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final Map\<Long,List\<Tree\> \> dumbmachine.generation.Mechanics.Fills.byColor — snapshot line 467
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.color](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final Set\<String\> dumbmachine.generation.Mechanics.Fills.derivedKeys — snapshot line 468
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- int dumbmachine.generation.Mechanics.Fills.firings — snapshot line 469
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.firings](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- boolean dumbmachine.generation.Mechanics.Fills.truncated — snapshot line 470
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.truncated](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- boolean dumbmachine.generation.Mechanics.Fills.built — snapshot line 471
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- final int dumbmachine.generation.Mechanics.Fills.FILLS\_DEPTH — snapshot line 472
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- dumbmachine.generation.Mechanics.Fills.Fills(RuleBank.Bank bank, Reservoir reservoir, Bounds bounds) — snapshot line 474
  - References: [dumbmachine.generation.Mechanics.Fills.bank](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Bounds](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Fills.bounds](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.executable](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Reservoir](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Fills.reservoir](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
  - Referenced by: [dumbmachine.generation.Mechanics.completeInternal](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
- boolean dumbmachine.generation.Mechanics.Fills.truncated() — snapshot line 479
  - References: [dumbmachine.generation.Mechanics.Fills.truncated](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- int dumbmachine.generation.Mechanics.Fills.firings() — snapshot line 480
  - References: [dumbmachine.generation.Mechanics.Fills.firings](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- List\< Tree \> dumbmachine.generation.Mechanics.Fills.color(long color) — snapshot line 482
  - References: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.byColor](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.color](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.color](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- void dumbmachine.generation.Mechanics.Fills.build() — snapshot line 486
  - References: [dumbmachine.generation.Mechanics.Fills.bank](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.bounds](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.built](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.byColor](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.derivedKeys](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.elementsConcat](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Fills.executable](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.clips.CompositionRunner.Fact](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.generation.Mechanics.Fills.FILLS\_DEPTH](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.firings](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Fills.reservoir](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.clips.CompositionRunner.run](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.generation.Mechanics.Fills.total](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md), [dumbmachine.generation.Mechanics.Tree](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Fills.truncated](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.color](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
- static int dumbmachine.generation.Mechanics.Fills.total(Map\< Long, List\< Tree \> \> d) — snapshot line 563
  - Referenced by: [dumbmachine.generation.Mechanics.Fills.build](dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md)
