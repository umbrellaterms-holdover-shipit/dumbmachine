<!-- Ratchet generated index; do not edit. -->
# dumbmachine::settings

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/settings/ModelCatalog.java](../../../../src/main/java/dumbmachine/settings/ModelCatalog.java) (snapshot line 1)

Doxygen XML: [namespacedumbmachine\_1\_1settings.xml](../../doxygen/xml/namespacedumbmachine_1_1settings.xml)

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [REAL\_CORPUS\_ACCEPTANCE P1: Responsive UI Verification at Additional Viewport Sizes/DPI](../../../ratchet/gaps/04-responsive-ui-additional-sizes.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 1

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ModelSettingsTest.java](../../../../src/test/java/dumbmachine/ModelSettingsTest.java) — line 29

## Members

- record dumbmachine.settings.ModelSettings(String key, String authorModel, String oracleModel, int authorTokens, int oracleTokens, String authorEffort, String oracleEffort, int authorTimeoutSeconds, int oracleTimeoutSeconds) — snapshot line 10
  - Application-wide local settings, modeled on AnaCat. No credential goes in SQLite or telemetry.
  - References: [dumbmachine.settings.ModelSettings](dumbmachine-settings-namespacedumbmachine-1-1settings-9112efbe5d.md)
  - Referenced by: [dumbmachine.ModelSettingsTest.main](dumbmachine-ModelSettingsTest-classdumbmachine-1-1-model-settings-test-8f999270b2.md), [dumbmachine.settings.ModelSettings](dumbmachine-settings-namespacedumbmachine-1-1settings-9112efbe5d.md), [dumbmachine.settings.ModelCatalog.parse](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
