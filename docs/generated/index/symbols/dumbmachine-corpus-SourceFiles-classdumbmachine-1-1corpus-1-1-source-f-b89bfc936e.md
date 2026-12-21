<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::SourceFiles

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/SourceFiles.java](../../../../src/main/java/dumbmachine/corpus/SourceFiles.java) (snapshot line 13)

Lossless source material: exact file bytes, detected encoding, and exact byte-offset spans. Offsets are byte offsets into the stored bytes; slicing a span and dec
...\[excerpt omitted\]...
act material. Segmentation is reversible: the ordered line spans of a file cover \[0,size) contiguously and rejoin to the exact bytes.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_source\_files.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_source_files.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [source\_files](../database/source-files-b2983be8c3.md) — source line 46
- [source\_spans](../database/source-spans-15ecec5dbc.md) — source line 69

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java) — line 51
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 155

## Members

- final Connection dumbmachine.corpus.SourceFiles.c — snapshot line 18
  - Referenced by: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.file](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.files](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.registerSpanInTransaction](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.segments](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.SourceFiles](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.span](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- record dumbmachine.corpus.SourceFiles.FileRow(long id, long sourceId, String relPath, String digest, long size, String encoding) — snapshot line 14
  - Referenced by: [dumbmachine.SourceCorpusTest.byPath](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.SourceFiles.file](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.files](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- record dumbmachine.corpus.SourceFiles.Span(long id, long fileId, long start, long end, String surface) — snapshot line 15
  - Referenced by: [dumbmachine.corpus.SourceFiles.segments](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.span](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- record dumbmachine.corpus.SourceFiles.Decoded(String label, Charset charset, boolean bom, String text, boolean strict) — snapshot line 16
  - References: [dumbmachine.corpus.SourceFiles.text](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeStrictOr](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sliceText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- dumbmachine.corpus.SourceFiles.SourceFiles(Connection c) — snapshot line 19
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- FileRow dumbmachine.corpus.SourceFiles.file(long id) — snapshot line 45
  - A file row for a source (does not load the content BLOB).
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.FileRow](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- List\< FileRow \> dumbmachine.corpus.SourceFiles.files(long sourceId) — snapshot line 51
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.FileRow](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- byte\[\] dumbmachine.corpus.SourceFiles.bytes(long fileId) — snapshot line 59
  - Exact original bytes (lossless snapshot).
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeStrictOr](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sha256](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sliceBytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sliceText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.text](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- String dumbmachine.corpus.SourceFiles.text(long fileId) — snapshot line 66
  - Exact text of the file decoded with its detected charset (REPLACE for unsupported encodings).
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeStrictOr](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.lineRanges](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- Span dumbmachine.corpus.SourceFiles.span(long id) — snapshot line 68
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.SourceFiles.Span](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- List\< Span \> dumbmachine.corpus.SourceFiles.segments(long fileId) — snapshot line 75
  - Ordered line spans; contiguous and covering \[0,size) exactly (reversible segmentation).
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.SourceFiles.Span](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- byte\[\] dumbmachine.corpus.SourceFiles.sliceBytes(long fileId, long start, long end) — snapshot line 83
  - Exact byte slice of a file.
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.sliceText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- String dumbmachine.corpus.SourceFiles.sliceText(long fileId, long start, long end) — snapshot line 89
  - Exact slice decoded with the file's charset (validated like sliceBytes ).
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sliceBytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- long dumbmachine.corpus.SourceFiles.registerSpan(long fileId, long start, long end) — snapshot line 94
  - Register an exact arbitrary span; returns its id (existing span reused).
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- long dumbmachine.corpus.SourceFiles.registerSpanInTransaction(long fileId, long start, long end, String surface) — snapshot line 102
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- static Decoded dumbmachine.corpus.SourceFiles.decode(byte\[\] bytes) — snapshot line 22
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decodeStrictOr](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.decodeText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.SourceFiles.registerSpan](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.sliceText](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- static Decoded dumbmachine.corpus.SourceFiles.decodeStrictOr(byte\[\] bytes, int offset, Charset charset, String label, boolean bom) — snapshot line 31
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.Decoded](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.text](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- static long dumbmachine.corpus.SourceFiles.len(int cp, Charset charset) — snapshot line 133
  - Referenced by: [dumbmachine.corpus.SourceFiles.lineRanges](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- static String dumbmachine.corpus.SourceFiles.sha256(byte\[\] bytes) — snapshot line 37
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.importFolder](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.corpus.FolderImporter.manifest](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- static String dumbmachine.corpus.SourceFiles.decodeText(byte\[\] bytes) — snapshot line 67
  - References: [dumbmachine.corpus.SourceFiles.bytes](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.decode](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.SourceFiles.text](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
- static List\< long\[\]\> dumbmachine.corpus.SourceFiles.lineRanges(String text, Charset charset) — snapshot line 112
  - Byte ranges of consecutive lines (each line includes its terminator run). Charset must round-trip. Unsupported encodings are registered as a single whole-file span instead.
  - References: [dumbmachine.corpus.SourceFiles.len](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.text](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.corpus.FolderImporter.registerSegments](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md)
- long dumbmachine.corpus.SourceFiles.registerSpan(long fileId, long start, long end, String surface) — snapshot line 106
  - References: [dumbmachine.corpus.SourceFiles.c](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.SourceFiles.registerSpanInTransaction](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
