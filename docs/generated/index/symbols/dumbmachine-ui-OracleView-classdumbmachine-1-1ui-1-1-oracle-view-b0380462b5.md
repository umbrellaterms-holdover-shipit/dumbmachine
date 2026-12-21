<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::OracleView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/OracleView.java](../../../../src/main/java/dumbmachine/ui/OracleView.java) (snapshot line 17)

Persistent experiment control; reads application-wide credentials at dispatch.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_oracle\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_oracle_view.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 3
- [experiments](../database/experiments-8b2df81cc3.md) — source line 24
- [oracle\_configs](../database/oracle-configs-20a24b747f.md) — source line 36
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md) — source line 41
- [queries](../database/queries-07193df400.md) — source line 41
- [observations](../database/observations-bfc5a6b45b.md) — source line 41

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.ui.OracleView.OracleView() — snapshot line 18
- static VBox dumbmachine.ui.OracleView.open(Executor executor, Path db) — snapshot line 19
  - References: [dumbmachine.ui.OracleView.format](dumbmachine-ui-OracleView-classdumbmachine-1-1ui-1-1-oracle-view-b0380462b5.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.oracle.OracleQueue.OracleQueue](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- static String dumbmachine.ui.OracleView.format(OracleQueue.Progress p) — snapshot line 80
  - Referenced by: [dumbmachine.ui.OracleView.open](dumbmachine-ui-OracleView-classdumbmachine-1-1ui-1-1-oracle-view-b0380462b5.md)
