<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateESourceTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) (snapshot line 24)

Gate E — source output (spec §7): a tiny REAL Java corpus (two class files sharing a skeleton, differing only in class-name and numeric-literal spans), scripted a
...\[excerpt omitted\]...
 known safe fixture with the locally available JDK. No domain-specific engine, no hard-coded results, no generated-program execution.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_e\_source\_test.xml](../../doxygen/xml/classdumbmachine_1_1_gate_e_source_test.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [source\_files](../database/source-files-b2983be8c3.md) — source line 52
- [sentences](../database/sentences-523411ab0c.md) — source line 53
- [colors](../database/colors-5f40adcebb.md) — source line 79
- [productions](../database/productions-1754e706ee.md) — source line 114
- [derivations](../database/derivations-4008117351.md) — source line 115

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.GateESourceTest.check(boolean b, String s) — snapshot line 25
  - Referenced by: [dumbmachine.GateESourceTest.compile](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md), [dumbmachine.GateESourceTest.main](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md)
- static void dumbmachine.GateESourceTest.compile(Path source, Path outDir) — snapshot line 151
  - Compile one known safe .java fixture with the locally available JDK. Never run it.
  - References: [dumbmachine.GateESourceTest.check](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md)
- static void dumbmachine.GateESourceTest.main(String\[\] args) — snapshot line 36
  - References: [dumbmachine.GateESourceTest.check](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md), [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
