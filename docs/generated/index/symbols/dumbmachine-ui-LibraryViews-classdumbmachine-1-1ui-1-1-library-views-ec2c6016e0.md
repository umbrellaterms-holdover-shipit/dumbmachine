<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::LibraryViews

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/LibraryViews.java](../../../../src/main/java/dumbmachine/ui/LibraryViews.java) (snapshot line 24)

Bounded read-only inspectors and corpus import. All database work runs off the FX thread.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_library\_views.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_library_views.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [source\_sentences](../database/source-sentences-2575a68cc2.md) — source line 31
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 31
- [colors](../database/colors-5f40adcebb.md) — source line 32
- [tokens](../database/tokens-c51e455b41.md) — source line 32
- [fragments](../database/fragments-d1525eb2d2.md) — source line 32
- [productions](../database/productions-1754e706ee.md) — source line 34
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 34
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 34
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 34
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 35
- [experiments](../database/experiments-8b2df81cc3.md) — source line 35
- [queries](../database/queries-07193df400.md) — source line 36
- [observations](../database/observations-bfc5a6b45b.md) — source line 36
- [sentences](../database/sentences-523411ab0c.md) — source line 39
- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md) — source line 40
- [archive\_messages](../database/archive-messages-f697724781.md) — source line 40
- [source\_files](../database/source-files-b2983be8c3.md) — source line 43

## Tests mentioning this source symbol

(none found)

## Members

- final Executor dumbmachine.ui.LibraryViews.executor — snapshot line 25
  - Referenced by: [dumbmachine.ui.LibraryViews.LibraryViews](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.open](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- final Window dumbmachine.ui.LibraryViews.owner — snapshot line 26
  - Referenced by: [dumbmachine.ui.LibraryViews.LibraryViews](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- final Path dumbmachine.ui.LibraryViews.db — snapshot line 27
  - Referenced by: [dumbmachine.ui.LibraryViews.LibraryViews](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.open](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- final int dumbmachine.ui.LibraryViews.PAGE\_SIZE — snapshot line 28
  - Referenced by: [dumbmachine.ui.LibraryViews.open](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- final Map\<String,View\> dumbmachine.ui.LibraryViews.VIEWS — snapshot line 30
  - Referenced by: [dumbmachine.ui.LibraryViews.open](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.supports](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- final View dumbmachine.ui.LibraryViews.COLORS — snapshot line 38
- final View dumbmachine.ui.LibraryViews.SENTENCES — snapshot line 39
- final View dumbmachine.ui.LibraryViews.ARCHIVES — snapshot line 40
- final View dumbmachine.ui.LibraryViews.RULES — snapshot line 41
- final View dumbmachine.ui.LibraryViews.FILES — snapshot line 43
- final View dumbmachine.ui.LibraryViews.TRANSCRIPTS — snapshot line 44
- record dumbmachine.ui.LibraryViews.View(String sql, List\< String \> columns) — snapshot line 29
  - Referenced by: [dumbmachine.ui.LibraryViews.open](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- dumbmachine.ui.LibraryViews.LibraryViews(Executor executor, Window owner, Path db) — snapshot line 46
  - References: [dumbmachine.ui.LibraryViews.db](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.executor](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.owner](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- boolean dumbmachine.ui.LibraryViews.supports(String name) — snapshot line 47
  - References: [dumbmachine.ui.LibraryViews.VIEWS](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
- VBox dumbmachine.ui.LibraryViews.open(String name) — snapshot line 49
  - References: [dumbmachine.ui.LibraryViews.db](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.executor](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.ui.LibraryViews.PAGE\_SIZE](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.ui.LibraryViews.View](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.LibraryViews.VIEWS](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md)
