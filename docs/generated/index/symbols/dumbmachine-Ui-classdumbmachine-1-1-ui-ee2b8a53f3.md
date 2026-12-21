<!-- Ratchet generated index; do not edit. -->
# dumbmachine::Ui

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/Ui.java](../../../../src/testfx/java/dumbmachine/Ui.java) (snapshot line 12)

Test-fx helper for the deliberate session-budget renewal confirmation (REAL\_CORPUS\_ACCEPTANCE P0): changing the persisted session limit at Start opens a modal con
...\[excerpt omitted\]...
alog's nested event loop pumps runLater callbacks, so the dismissal can be driven from the test thread while the Start handler waits.

Doxygen XML: [classdumbmachine\_1\_1\_ui.xml](../../doxygen/xml/classdumbmachine_1_1_ui.xml)

## Related documentation

(none found)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.Ui.Ui() — snapshot line 13
- static boolean dumbmachine.Ui.confirmRenewalIfShowing() — snapshot line 17
  - Confirm the budget-renewal dialog if one is showing. Non-blocking; returns true when a dialog was found and confirmed (call again after a beat if more dialogs may queue).
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
