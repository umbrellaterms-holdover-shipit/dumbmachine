<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::PageShell

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/PageShell.java](../../../../src/main/java/dumbmachine/ui/PageShell.java) (snapshot line 15)

REAL\_CORPUS\_ACCEPTANCE P4 (responsive GUI): one shared page shell for application screens. A page fills the window WIDTH (fit-to-width) and scrolls VERTICALLY as 
...\[excerpt omitted\]...
cle Start/Pause/Resume/Stop bar) is hosted OUTSIDE the scrolled region so the primary controls stay reachable while the page scrolls.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_page\_shell.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_page_shell.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.ui.PageShell.PageShell() — snapshot line 16
- static ScrollPane dumbmachine.ui.PageShell.wrap(Node page) — snapshot line 19
  - Wrap a page in the responsive shell: fit-to-width, independent vertical scroll.
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.ui.PageShell.stickyTop](dumbmachine-ui-PageShell-classdumbmachine-1-1ui-1-1-page-shell-9519a12935.md)
- static BorderPane dumbmachine.ui.PageShell.stickyTop(Node sticky, Node page) — snapshot line 31
  - Page with a sticky (non-scrolling) top region: controls stay visible while the page body scrolls beneath them. Used by the primary Learn workflow.
  - References: [dumbmachine.ui.PageShell.wrap](dumbmachine-ui-PageShell-classdumbmachine-1-1ui-1-1-page-shell-9519a12935.md)
  - Referenced by: [dumbmachine.ui.LearnView.open](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md)
