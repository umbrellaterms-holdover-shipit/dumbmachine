package dumbmachine.corpus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Milestone 1 corpus gate: real multi-format ingestion into embedded ArcadeDB with durable HF
 *  token sequences, dedup/split integrity, reversible source snapshots, artifacts and restart
 *  behavior. Uses temporary directories and the pinned tokenizer asset only. */
class CorpusStoreIntegrationTest {
    private static final String TRANSCRIPT = """
        USER: Hello there. The machine builds itself from evidence, doesn't it?

        ASSISTANT: Yes. Every rule it runs was learned from corpus material.
        Nothing is hand-written grammar.

        USER: Show me an utterance with   irregular spacing!
        """;

    private static void assumeTokenizerAsset() {
        assumeTrue(Files.isRegularFile(HfTokenizer.assetPath()),
            "tokenizer asset not fetched; run tools/setup-tokenizer.ps1");
    }

    private static String writeTranscript(Path dir, String name, String body) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, body, StandardCharsets.UTF_8);
        return file.toString();
    }

    @Test
    void emptyStoreIsReadyAndSurvivesReopen(@TempDir Path temp) throws Exception {
        Path store = temp.resolve("corpus");
        CorpusStore.CorpusSummary empty;
        try (CorpusStore corpus = CorpusStore.openOrCreate(store)) {
            empty = corpus.summary();
            assertEquals(0, empty.sources());
            assertEquals(0, empty.utterances());
            assertEquals(0, empty.occurrences());
            assertTrue(empty.dbBytes() > 0, "embedded database files exist");
            assertTrue(corpus.sources(10, 0).isEmpty());
            assertTrue(corpus.utterances(10, 0).isEmpty());
        }
        try (CorpusStore reopened = CorpusStore.openOrCreate(store)) {
            CorpusStore.CorpusSummary after = reopened.summary();
            assertEquals(empty.sources(), after.sources());
            assertEquals(empty.utterances(), after.utterances());
            assertEquals(empty.tokens(), after.tokens());
        }
    }

    @Test
    void transcriptImportInternsTokenSequencesAndRejectsCrossSplit(@TempDir Path temp) throws Exception {
        assumeTokenizerAsset();
        Path store = temp.resolve("corpus");
        String transcript = writeTranscript(temp, "chat-1.txt", TRANSCRIPT);
        String sourceRid;
        long tokensFirst;
        try (CorpusStore corpus = CorpusStore.openOrCreate(store)) {
            CorpusStore.TextImport result = corpus.importTranscript(Path.of(transcript), CorpusStore.Split.TRAIN,
                progress -> assertTrue(progress.items() > 0));
            sourceRid = result.sourceRid();
            assertTrue(result.progress().newUtterances() > 0);
            tokensFirst = corpus.summary().tokens();

            // Repeat import of identical content: idempotent, no new rows.
            CorpusStore.TextImport repeat = corpus.importTranscript(Path.of(transcript), CorpusStore.Split.TRAIN, p -> {});
            assertTrue(repeat.alreadyImported());
            assertEquals(tokensFirst, corpus.summary().tokens());

            // Same content under another split is rejected, never silently re-split.
            assertThrows(IllegalStateException.class,
                () -> corpus.importTranscript(Path.of(transcript), CorpusStore.Split.DEV, p -> {}));

            // Bounded pagination covers every utterance exactly once, TRAIN dense ids first.
            var all = corpus.utterances(1000, 0);
            int total = all.size();
            assertTrue(total >= 3);
            var page = corpus.utterances(2, 0);
            assertEquals(all.subList(0, 2), page);
            long dense = -1;
            for (CorpusStore.UtteranceRow row : all) {
                assertTrue(row.denseId() > dense, "dense ids ascend");
                dense = row.denseId();
                assertFalse(row.surface().isBlank());
                assertTrue(row.tokens() > 0);
            }
            assertEquals(total, corpus.summary().utterances());
            assertEquals(total, corpus.summary().trainUtterances());

            // Durable tokenization: stored ids decode to the exact surface; offsets ascend and
            // slice raw material on BMP text; identity recorded per row.
            HfTokenizer tokenizer = HfTokenizer.shared();
            int checked = 0;
            for (CorpusStore.UtteranceRow row : all) {
                CorpusStore.UtteranceDetail detail = corpus.utteranceDetail(row.rid());
                assertEquals(row.surface(), detail.surface());
                assertEquals(row.tokens(), detail.tokenIds().length);
                assertEquals(row.surface(), tokenizer.decode(detail.tokenIds()), "exact byte-level round trip");
                assertArrayEquals(detail.tokenIds(), tokenizer.encodeIds(detail.surface()),
                    "stored sequence is the pinned tokenizer's own encoding");
                assertEquals(tokenizer.identity(), detail.tokenizerIdentity());
                int previousEnd = -1;
                for (int i = 0; i < detail.tokenOffsets().length; i++) {
                    int start = detail.tokenOffsets()[i][0], end = detail.tokenOffsets()[i][1];
                    assertTrue(start >= previousEnd && end >= start, "offset spans ascend");
                    previousEnd = end;
                }
                checked++;
            }
            assertTrue(checked >= 3);
        }

        // Restart: everything durable, no re-tokenization needed (identity + sequences persist).
        try (CorpusStore reopened = CorpusStore.openOrCreate(store)) {
            CorpusStore.CorpusSummary summary = reopened.summary();
            assertEquals(1, summary.sources());
            assertEquals(tokensFirst, summary.tokens());
            var sources = reopened.sources(10, 0);
            assertEquals(1, sources.size());
            CorpusStore.SourceRow source = sources.get(0);
            assertEquals(sourceRid, source.rid());
            assertEquals("TRANSCRIPT", source.kind());
            assertTrue(source.complete());
            assertEquals("TRAIN", source.split());
            assertTrue(source.failure().isEmpty());
            var occurrences = reopened.occurrencesOfSource(sourceRid, 100, 0);
            assertEquals(3, occurrences.size(), "one occurrence row per contribution");
            assertEquals("user", occurrences.get(0).role());
            assertEquals("assistant", occurrences.get(1).role());
            assertFalse(occurrences.get(0).text().isBlank());
        }
    }

    @Test
    void plainTextArchiveAndFolderImportWithExactBytes(@TempDir Path temp) throws Exception {
        assumeTokenizerAsset();
        Path store = temp.resolve("corpus");

        Path textFile = temp.resolve("lines.txt");
        Files.write(textFile, List.of("First line of plain text.", "", "   ", "Second line, verbatim."),
            StandardCharsets.UTF_8);

        Path archive = temp.resolve("export.zip");
        String conversationJson = """
            [{"conversation_id":"c1","mapping":{
              "n1":{"message":{"id":"m1","author":{"role":"user"},
                "content":{"content_type":"text","parts":["What is two plus two?"]},"metadata":{}}},
              "n2":{"message":{"id":"m2","author":{"role":"assistant"},
                "content":{"content_type":"text","parts":["Two plus two is four."]},"metadata":{}}}
            }}]
            """;
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new java.util.zip.ZipEntry("conversations.json"));
            zip.write(conversationJson.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }

        Path folder = temp.resolve("srcroot");
        Files.createDirectories(folder.resolve("app"));
        Files.createDirectories(folder.resolve(".git"));
        Files.createDirectories(folder.resolve("node_modules"));
        String javaSource = "class Alpha {\r\n    int x = 3;\r\n}\r\n";
        Files.write(folder.resolve("app/Alpha.java"), javaSource.getBytes(StandardCharsets.UTF_8));
        Files.write(folder.resolve("app/readme.md"), "# Readme\nplain docs\n".getBytes(StandardCharsets.UTF_8));
        Files.write(folder.resolve(".env"), "SECRET_KEY=zzz".getBytes(StandardCharsets.UTF_8));
        Files.write(folder.resolve(".git/config"), "[core]".getBytes(StandardCharsets.UTF_8));
        Files.write(folder.resolve("node_modules/pkg.js"), "x".getBytes(StandardCharsets.UTF_8));

        try (CorpusStore corpus = CorpusStore.openOrCreate(store)) {
            CorpusStore.TextImport text = corpus.importTextFile(textFile, CorpusStore.Split.DEV, p -> {});
            assertEquals(2, text.progress().newUtterances(), "blank lines are formatting, not utterances");
            var devUtterances = corpus.utterances(100, 0).stream()
                .filter(r -> "DEV".equals(r.split())).toList();
            assertEquals(2, devUtterances.size());
            assertEquals(-1, devUtterances.get(0).denseId(), "DEV rows never claim TRAIN dense ids");
            assertEquals("First line of plain text.", devUtterances.get(0).surface());

            CorpusStore.TextImport archiveImport = corpus.importArchive(archive, CorpusStore.Split.TRAIN, p -> {});
            assertEquals(2, archiveImport.progress().newUtterances());

            CorpusStore.FolderImport folderImport = corpus.importFolder(folder, p -> {});
            assertEquals(2, folderImport.progress().files(), "secrets and VCS/dep dirs are excluded");
            assertEquals(1, folderImport.progress().secretsSkipped());
            assertFalse(folderImport.progress().truncated());
            CorpusStore.FolderImport folderRepeat = corpus.importFolder(folder, p -> {});
            assertTrue(folderRepeat.alreadyImported(), "manifest digest makes folder import idempotent");

            // Exact bytes and reversible spans for the CRLF Java file.
            byte[] expected = javaSource.getBytes(StandardCharsets.UTF_8);
            var rows = queryAll(corpus, "select from SourceFile where relPath = :p order by relPath",
                Map.of("p", "app/Alpha.java"));
            assertEquals(1, rows.size());
            byte[] stored = (byte[]) rows.get(0).get("bytes");
            assertArrayEquals(expected, stored, "source bytes stored exactly");
            assertEquals("UTF-8", rows.get(0).get("encoding"));
            var spans = queryAll(corpus,
                "select from FileSpan where fileId = :f order by startOffset",
                Map.of("f", rows.get(0).getIdentity()));
            assertTrue(spans.size() >= 3, "every line has an exact span");
            StringBuilder rejoined = new StringBuilder();
            long previousEnd = 0;
            for (var span : spans) {
                long start = ((Number) span.get("startOffset")).longValue();
                long end = ((Number) span.get("endOffset")).longValue();
                assertEquals(previousEnd, start, "line spans cover the file contiguously");
                previousEnd = end;
                rejoined.append(span.get("surface"));
            }
            assertEquals(javaSource, rejoined.toString(), "segmentation is reversible");
        }

        // Restart: all three source kinds and their rows survive.
        try (CorpusStore reopened = CorpusStore.openOrCreate(store)) {
            CorpusStore.CorpusSummary summary = reopened.summary();
            assertEquals(3, summary.sources(), "text + archive + folder");
            assertTrue(summary.utterances() >= 4);
            assertTrue(summary.tokens() > summary.utterances());
            assertEquals(HfTokenizer.REVISION, summary.tokenizerIdentity().split(" ")[0],
                "tokenizer identity recorded in corpus metadata");
        }
    }

    @Test
    void duplicateUtteranceAcrossSplitsIsRejected(@TempDir Path temp) throws Exception {
        assumeTokenizerAsset();
        Path store = temp.resolve("corpus");
        String first = writeTranscript(temp, "a.txt", "USER: Shared sentence lives here.\n");
        String second = writeTranscript(temp, "b.txt", "USER: A different opening. Shared sentence lives here.\n");
        try (CorpusStore corpus = CorpusStore.openOrCreate(store)) {
            corpus.importTranscript(Path.of(first), CorpusStore.Split.TRAIN, p -> {});
            // Second transcript has one novel and one shared utterance; importing into DEV would
            // move shared material across splits, so it is rejected outright (V3 semantics).
            assertThrows(IllegalStateException.class,
                () -> corpus.importTranscript(Path.of(second), CorpusStore.Split.DEV, p -> {}));
            // ...and the failed import leaves no utterances behind (batch rolled back).
            assertEquals(1, corpus.summary().utterances());
            var failed = corpus.sources(10, 0).stream().filter(s -> !s.complete()).toList();
            assertEquals(1, failed.size());
            assertTrue(!failed.get(0).failure().isEmpty(), "failure recorded on the source");
            // Same content, same split: allowed, dedup makes it a no-op for utterances.
            corpus.importTranscript(Path.of(second), CorpusStore.Split.TRAIN, p -> {});
            assertEquals(2, corpus.summary().utterances(), "novel utterance added, shared one deduped");
        }
    }

    @Test
    void artifactsAndBusyStore(@TempDir Path temp) throws Exception {
        Path store = temp.resolve("corpus");
        try (CorpusStore corpus = CorpusStore.openOrCreate(store)) {
            assertEquals(-1, corpus.artifactRevision("missing"));
            corpus.putArtifact("postings/train/alpha", new byte[]{1, 2, 3});
            assertEquals(1, corpus.artifactRevision("postings/train/alpha"));
            assertArrayEquals(new byte[]{1, 2, 3}, corpus.artifact("postings/train/alpha"));
            corpus.putArtifact("postings/train/alpha", new byte[]{4});
            assertEquals(2, corpus.artifactRevision("postings/train/alpha"));
            assertArrayEquals(new byte[]{4}, corpus.artifact("postings/train/alpha"));

            // The embedded store is single-process: a second open is an explicit busy state.
            assertThrows(CorpusStore.StoreBusyException.class, () -> CorpusStore.openOrCreate(store));
        }
        try (CorpusStore reopened = CorpusStore.openOrCreate(store)) {
            assertEquals(2, reopened.artifactRevision("postings/train/alpha"));
            assertArrayEquals(new byte[]{4}, reopened.artifact("postings/train/alpha"));
        }
    }

    private static List<com.arcadedb.database.Document> queryAll(CorpusStore corpus, String sql, Map<String, Object> params) {
        var out = new java.util.ArrayList<com.arcadedb.database.Document>();
        try (var rs = corpus.database().command("sql", sql, params)) {
            while (rs.hasNext()) {
                com.arcadedb.query.sql.executor.Result result = rs.next();
                out.add(result.getElement().orElseThrow().asDocument());
            }
        }
        return out;
    }
}
