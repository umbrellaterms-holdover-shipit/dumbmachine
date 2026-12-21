<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::FolderImporter

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/FolderImporter.java](../../../../src/main/java/dumbmachine/corpus/FolderImporter.java) (snapshot line 17)

Lossless import of a local source-folder snapshot: exact bytes per file, detected encoding, reversible line segmentation, secret-file exclusion, VCS/build-dir skipping and bounded size. Source folders are snapshot material, not English sentences; vocabulary seeding does not apply.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_folder\_importer.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_folder_importer.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 16
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 37
- [source\_files](../database/source-files-b2983be8c3.md) — source line 56

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java) — line 47
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) — line 47
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 54
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 50
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 48
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 138

## Members

- final long dumbmachine.corpus.FolderImporter.FILE\_MAX — snapshot line 20
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- final long dumbmachine.corpus.FolderImporter.TOTAL\_MAX — snapshot line 20
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- final int dumbmachine.corpus.FolderImporter.COUNT\_MAX — snapshot line 21
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.walk](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- final Set\<String\> dumbmachine.corpus.FolderImporter.SKIP\_DIRS — snapshot line 22
  - Referenced by: [dumbmachine.corpus.FolderImporter.walk](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- final Connection dumbmachine.corpus.FolderImporter.c — snapshot line 25
  - Referenced by: [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.registerSegments](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.sliceText](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- record dumbmachine.corpus.FolderImporter.Progress(long files, long bytes, long secretsSkipped, long otherSkipped, boolean truncated) — snapshot line 18
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.Result](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- record dumbmachine.corpus.FolderImporter.Result(long sourceId, Progress progress, boolean alreadyImported) — snapshot line 19
  - References: [dumbmachine.corpus.FolderImporter.Progress](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- dumbmachine.corpus.FolderImporter.FolderImporter(Connection c) — snapshot line 26
  - References: [dumbmachine.corpus.FolderImporter.c](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.GateDLearningTest.main](dumbmachine-GateDLearningTest-classdumbmachine-1-1-gate-d-learning-tes-247b36fd70.md), [dumbmachine.GateESourceTest.main](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md), [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md)
- Result dumbmachine.corpus.FolderImporter.importFolder(Path root, Consumer\< Progress \> progress) — snapshot line 28
  - References: [dumbmachine.corpus.FolderImporter.c](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.COUNT\_MAX](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.FILE\_MAX](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.FolderImporter.manifest](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.FolderImporter.Progress](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.registerSegments](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.Result](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.secretCount](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.SourceFiles.sha256](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.SourceFiles](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.TOTAL\_MAX](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.FolderImporter.walk](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static int dumbmachine.corpus.FolderImporter.secretCount(Map\< String, String \> reasons) — snapshot line 67
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static void dumbmachine.corpus.FolderImporter.registerSegments(SourceFiles sourceFiles, Connection c, long fileId, SourceFiles.Decoded decoded) — snapshot line 69
  - References: [dumbmachine.corpus.FolderImporter.bomLength](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.c](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.SourceFiles.lineRanges](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.sliceText](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static String dumbmachine.corpus.FolderImporter.sliceText(Connection c, long fileId, Charset charset, long start, long end) — snapshot line 88
  - References: [dumbmachine.corpus.FolderImporter.c](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.registerSegments](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static int dumbmachine.corpus.FolderImporter.bomLength(String label) — snapshot line 95
  - Referenced by: [dumbmachine.corpus.FolderImporter.registerSegments](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static void dumbmachine.corpus.FolderImporter.walk(Path dir, Map\< String, Path \> files, Map\< String, String \> reasons) — snapshot line 97
  - References: [dumbmachine.corpus.FolderImporter.COUNT\_MAX](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.isSecret](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.SKIP\_DIRS](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static String dumbmachine.corpus.FolderImporter.manifest(Path root, Map\< String, Path \> files) — snapshot line 129
  - Stable folder digest over the sorted (relPath, per-file digest) manifest.
  - References: [dumbmachine.corpus.SourceFiles.sha256](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static boolean dumbmachine.corpus.FolderImporter.isSecret(String name) — snapshot line 117
  - Exact-name and extension deny-list so credentials/keys are never snapshotted or previewed.
  - Referenced by: [dumbmachine.corpus.FolderImporter.walk](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
