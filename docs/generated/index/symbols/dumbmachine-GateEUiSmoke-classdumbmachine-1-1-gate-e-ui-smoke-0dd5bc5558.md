<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateEUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) (snapshot line 29)

Gate E UX exercise on a REAL JavaFX toolkit: build an exact-spans Java grammar fixture, open the actual Generator view in a real (off-screen) Stage, run real boun
...\[excerpt omitted\]...
 compared byte-for-byte against the expected novel source. Real glass/event-loop/layout/skins throughout; no mocks; no domain engine.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_e\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_e_ui_smoke.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 4
- [colors](../database/colors-5f40adcebb.md) — source line 125
- [source\_files](../database/source-files-b2983be8c3.md) — source line 140

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.GateEUiSmoke.check(boolean b, String s) — snapshot line 30
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.GateEUiSmoke.onFx](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static void dumbmachine.GateEUiSmoke.main2(String\[\] args, Path dir) — snapshot line 38
  - References: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.main](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static String\[\] dumbmachine.GateEUiSmoke.buildFixture(Path dir, Path db) — snapshot line 128
  - Headless fixture on core APIs: import the tiny Java corpus, build an exact-spans fixture grammar directly (file byte ranges -\> fragments, class-name and numeric-l
...\[excerpt omitted\]...
ify the novel mixed combination generates, and return the version/color ids plus the expected novel surface and its export file name.
  - References: [dumbmachine.GateEUiSmoke.check](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.SourceExport.fileName](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Basis.INFERRED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.corpus.SourceFiles.SourceFiles](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.production.GrammarStore.State.VALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.main2](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static\< T \> T dumbmachine.GateEUiSmoke.onFx(Callable\< T \> work) — snapshot line 183
  - References: [dumbmachine.GateEUiSmoke.check](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.fxBool](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.GateEUiSmoke.onFxQuietly](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static void dumbmachine.GateEUiSmoke.onFxQuietly(Runnable work) — snapshot line 191
  - References: [dumbmachine.GateEUiSmoke.onFx](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static boolean dumbmachine.GateEUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 194
  - References: [dumbmachine.GateEUiSmoke.onFx](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static boolean dumbmachine.GateEUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 197
- static TextField dumbmachine.GateEUiSmoke.field(Stage stage, String prompt) — snapshot line 205
- static Button dumbmachine.GateEUiSmoke.button(Stage stage, String text) — snapshot line 211
- static ListView dumbmachine.GateEUiSmoke.list(Stage stage) — snapshot line 218
  - References: [dumbmachine.GateEUiSmoke.list](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.list](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.GateEUiSmoke.outputs](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static List\< Generator.Output \> dumbmachine.GateEUiSmoke.outputs(Stage stage) — snapshot line 222
  - References: [dumbmachine.GateEUiSmoke.list](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.Generator.Output](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- static void dumbmachine.GateEUiSmoke.deleteBestEffort(Path dir) — snapshot line 229
  - Windows keeps WAL handles briefly after the last close; deleting is best-effort here.
  - Referenced by: [dumbmachine.GateEUiSmoke.main](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- static void dumbmachine.GateEUiSmoke.main(String\[\] args) — snapshot line 32
  - References: [dumbmachine.GateEUiSmoke.deleteBestEffort](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.GateEUiSmoke.main2](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
