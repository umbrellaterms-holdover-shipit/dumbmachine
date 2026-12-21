<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::Mechanics

## Symbols

- [dumbmachine::generation::Mechanics::Chart](../symbols/dumbmachine-generation-Mechanics-Chart-classdumbmachine-1-1generation--b7fa9df5e1.md) (class, 31 members) — [src/main/java/dumbmachine/generation/Mechanics.java](../../../../src/main/java/dumbmachine/generation/Mechanics.java)
  - Bounded chart over exact material: stored memberships plus derived colors via CLIPS rounds. Hypotheses are created separately and never feed back as facts. Read-only.
  - Members: c, version, material, bank, bounds, executable, parses, dedupe, deadline, parsesCount, firings, truncated, Chart, run, add, hasFullCoverage, fullCoverage, hasColor, hypotheses, checkCancel, keyOf, loadKnown, applyConstant, Snapshot, snapshotFacts, tile, Placement, Walk, walk, parseAt, dfsHyp
- [dumbmachine::generation::Mechanics::Fills](../symbols/dumbmachine-generation-Mechanics-Fills-classdumbmachine-1-1generation--48bfc834fe.md) (class, 16 members) — [src/main/java/dumbmachine/generation/Mechanics.java](../../../../src/main/java/dumbmachine/generation/Mechanics.java)
  - Bounded read-only derive machinery for completion fills: stored VALID memberships plus rule compositions assembled from the same CLIPS-worker candidates generation uses.
  - Members: bank, executable, reservoir, bounds, byColor, derivedKeys, firings, truncated, built, FILLS\_DEPTH, Fills, color, build, total

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [derivations](../database/derivations-4008117351.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [productions](../database/productions-1754e706ee.md)
- [queries](../database/queries-07193df400.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java)
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
