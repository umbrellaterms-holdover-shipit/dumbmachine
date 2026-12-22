package dumbmachine.corpus;

import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;
import com.arcadedb.database.Database;
import com.arcadedb.database.DatabaseFactory;
import com.arcadedb.database.Identifiable;
import com.arcadedb.database.MutableDocument;
import com.arcadedb.database.RID;
import com.arcadedb.database.Record;
import com.arcadedb.exception.ArcadeDBException;
import com.arcadedb.graph.MutableVertex;
import com.arcadedb.graph.Vertex;
import com.arcadedb.query.sql.executor.Result;
import com.arcadedb.query.sql.executor.ResultSet;
import com.arcadedb.schema.DocumentType;
import com.arcadedb.schema.Schema;
import com.arcadedb.schema.Type;
import com.arcadedb.schema.VertexType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * The authoritative V4 durable corpus store on embedded ArcadeDB.
 *
 * <p>Owns immutable sources with hashes/format/provenance/split and raw original text or bytes,
 * exact ordered spans, utterance identities, compact HF token sequences and durable computed
 * artifacts. Design points mandated by the architecture:
 * <ul>
 *   <li>Sources, occurrences and utterances are graph vertices (part of the authoritative graph);
 *       positional/per-file material uses typed documents with composite indexes
 *       ({@code SourceFile}/{@code FileSpan}). No relational join emulation.</li>
 *   <li>Message content identity ({@code Message}: role + normalized-text digest, text stored once)
 *       is separate from occurrence provenance ({@code Occurrence}: one row per appearance, with
 *       entry/conversation/external id and ordinal). Utterance identity is the exact segmented
 *       surface digest.</li>
 *   <li>Token sequences persist as compact binary ({@link TokenSeq}) with the tokenizer identity
 *       recorded per row; reopening never re-tokenizes unchanged content. HF token ids are
 *       vocabulary ids, never learned color ids.</li>
 *   <li>Dense corpus-local integer ids are assigned only to the TRAIN domain (the bitmap domain)
 *       with an explicit revision counter in {@code CorpusMeta}; database RIDs are never converted
 *       into these ids.</li>
 *   <li>Imports run as batched transactions ({@link #BATCH_MESSAGES} messages or
 *       {@link #BATCH_FILES} files per transaction), never one transaction per token or row;
 *       progress is reported per batch, cancellation honors thread interruption, and repeat or
 *       resumed imports are idempotent (digest dedup plus committed {@code messagesDone} cursor).</li>
 *   <li>Cross-split utterance conflicts reject the import (recorded on the source, never silently
 *       merged). Raw text is preserved verbatim: no normalization, NFC or whitespace rewriting.</li>
 * </ul>
 */
public final class CorpusStore implements AutoCloseable {
    public enum Split { TRAIN, DEV, TEST }

    public static final int SCHEMA_VERSION = 1;
    /** Surfaces above this bound are rejected (matches retained CLASSIFY literal caps). */
    public static final int MAX_SURFACE = 4096;
    public static final int BATCH_MESSAGES = 200;
    public static final int BATCH_FILES = 50;
    private static final long FOLDER_FILE_MAX = 16L * 1024 * 1024, FOLDER_TOTAL_MAX = 256L * 1024 * 1024;
    private static final int FOLDER_COUNT_MAX = 10000;
    private static final List<String> SKIP_DIRS = List.of(".git", ".svn", ".hg", "node_modules", "target", "out", "build",
        "__pycache__", ".idea", ".gradle", ".vscode");

    private static final String T_SOURCE = "Source", T_OCCURRENCE = "Occurrence", T_UTTERANCE = "Utterance",
        T_MESSAGE = "Message", T_SOURCEFILE = "SourceFile", T_FILESPAN = "FileSpan",
        T_ARTIFACT = "Artifact", T_META = "CorpusMeta", E_SAYS = "Says";

    /** Thrown when the embedded store directory is locked by another process; the caller may retry. */
    public static final class StoreBusyException extends IOException {
        public StoreBusyException(Path path, Throwable cause) {
            super("Store busy (locked by another process?): " + path, cause);
        }
    }

    /** Raised on thread interruption during import; committed batches remain (resumable). */
    public static final class ImportCancelled extends RuntimeException {
        public ImportCancelled() { super("Import cancelled"); }
    }

    public record TextProgress(long items, long duplicates, long utterances, long newUtterances) {}
    public record TextImport(String sourceRid, String name, boolean alreadyImported, TextProgress progress) {}
    public record FolderProgress(long files, long bytes, long secretsSkipped, long otherSkipped, boolean truncated) {}
    public record FolderImport(String sourceRid, String name, boolean alreadyImported, FolderProgress progress) {}

    public record SourceRow(String rid, String name, String kind, String split, String digest,
                            long items, long utterances, long duplicates, boolean complete, String failure) {}
    public record UtteranceRow(String rid, long denseId, String split, String surface, int chars, int tokens) {}
    public record OccurrenceRow(long ordinal, String role, String entry, String conversation, String externalId,
                                String messageRid, String text) {}

    /** Corpus/split summary: counts, tokenizer identity, database footprint. Counters come from
     *  maintained aggregates ({@code CorpusMeta}), not full scans. */
    public record CorpusSummary(long sources, long occurrences, long utterances, long trainUtterances,
                                long tokens, long dbBytes, String tokenizerIdentity, int schemaVersion) {}

    public record UtteranceDetail(String surface, String split, String tokenizerIdentity, long denseId,
                                  long[] tokenIds, int[][] tokenOffsets) {}

    private record SourceLookup(String rid, boolean complete, long messagesDone, String split) {}

    private final Database db;
    private final Path directory;

    private CorpusStore(Database db, Path directory) {
        this.db = db;
        this.directory = directory;
    }

    public static boolean exists(Path directory) {
        return new DatabaseFactory(directory.toString()).exists();
    }

    /** Opens or creates the embedded store; {@link StoreBusyException} when another process holds it. */
    public static CorpusStore openOrCreate(Path directory) throws StoreBusyException {
        try {
            DatabaseFactory factory = new DatabaseFactory(directory.toString());
            Database db = factory.exists() ? factory.open() : factory.create();
            CorpusStore store = new CorpusStore(db, directory);
            store.ensureSchema();
            return store;
        } catch (RuntimeException e) {
            if (isLockConflict(e)) throw new StoreBusyException(directory, e);
            throw e;
        }
    }

    private static boolean isLockConflict(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getClass().getName().contains("Lock")) return true;
            String message = t.getMessage();
            if (message != null) {
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains("lock") || lower.contains("already in use")) return true;
            }
        }
        return false;
    }

    private void ensureSchema() {
        VertexType source = vertexType(T_SOURCE);
        property(source, "name", Type.STRING);
        property(source, "kind", Type.STRING);
        property(source, "split", Type.STRING);
        property(source, "digest", Type.STRING);
        property(source, "complete", Type.BOOLEAN);
        property(source, "failure", Type.STRING);
        property(source, "items", Type.LONG);
        property(source, "utterances", Type.LONG);
        property(source, "duplicates", Type.LONG);
        property(source, "messagesDone", Type.LONG);
        indexHash(T_SOURCE, "digest");

        VertexType occurrence = vertexType(T_OCCURRENCE);
        property(occurrence, "sourceId", Type.LINK);
        property(occurrence, "messageId", Type.LINK);
        property(occurrence, "ordinal", Type.LONG);
        property(occurrence, "role", Type.STRING);
        property(occurrence, "entry", Type.STRING);
        property(occurrence, "conversation", Type.STRING);
        property(occurrence, "externalId", Type.STRING);
        property(occurrence, "text", Type.STRING); // direct text rows carry their own surface
        index(Schema.INDEX_TYPE.LSM_TREE, false, T_OCCURRENCE, "sourceId", "ordinal");

        VertexType utterance = vertexType(T_UTTERANCE);
        property(utterance, "surface", Type.STRING);
        property(utterance, "digest", Type.STRING);
        property(utterance, "split", Type.STRING);
        property(utterance, "denseId", Type.INTEGER);
        property(utterance, "charLength", Type.INTEGER);
        property(utterance, "tokenCount", Type.INTEGER);
        property(utterance, "tokenIds", Type.BINARY);
        property(utterance, "tokenOffsets", Type.BINARY);
        property(utterance, "tokenizerIdentity", Type.STRING);
        indexHash(T_UTTERANCE, "digest");
        index(Schema.INDEX_TYPE.LSM_TREE, true, T_UTTERANCE, "denseId");

        DocumentType message = vertexType(T_MESSAGE);
        property(message, "role", Type.STRING);
        property(message, "digest", Type.STRING);
        property(message, "split", Type.STRING);
        property(message, "text", Type.STRING);
        indexHash(T_MESSAGE, "role", "digest");

        var says = db.getSchema().getOrCreateEdgeType(E_SAYS);
        property(says, "position", Type.INTEGER);

        DocumentType sourceFile = db.getSchema().getOrCreateDocumentType(T_SOURCEFILE);
        property(sourceFile, "sourceId", Type.LINK);
        property(sourceFile, "relPath", Type.STRING);
        property(sourceFile, "digest", Type.STRING);
        property(sourceFile, "size", Type.LONG);
        property(sourceFile, "encoding", Type.STRING);
        property(sourceFile, "bytes", Type.BINARY);
        indexHash(T_SOURCEFILE, "digest");

        DocumentType fileSpan = db.getSchema().getOrCreateDocumentType(T_FILESPAN);
        property(fileSpan, "fileId", Type.LINK);
        property(fileSpan, "startOffset", Type.LONG);
        property(fileSpan, "endOffset", Type.LONG);
        property(fileSpan, "surface", Type.STRING);
        index(Schema.INDEX_TYPE.LSM_TREE, false, T_FILESPAN, "fileId", "startOffset", "endOffset");

        DocumentType artifact = db.getSchema().getOrCreateDocumentType(T_ARTIFACT);
        property(artifact, "key", Type.STRING);
        property(artifact, "revision", Type.LONG);
        property(artifact, "payload", Type.BINARY);
        indexHash(T_ARTIFACT, "key");

        DocumentType meta = db.getSchema().getOrCreateDocumentType(T_META);
        property(meta, "singleton", Type.INTEGER);
        property(meta, "schemaVersion", Type.INTEGER);
        property(meta, "trainUtterances", Type.LONG);
        property(meta, "totalUtterances", Type.LONG);
        property(meta, "totalOccurrences", Type.LONG);
        property(meta, "totalTokens", Type.LONG);
        property(meta, "tokenizerIdentity", Type.STRING);
        ensureMeta();
        backfillLegacyDenseIds();
    }

    /** One-time migration for stores written before dense ids went universal: rows with a null
     *  denseId are invisible to index-ordered pagination. The guard is two cheap lookups (meta
     *  aggregate + index max); the backfill itself runs only when they disagree. */
    private void backfillLegacyDenseIds() {
        long total = aggregate("totalUtterances");
        long max = maxDenseId();
        if (total == 0 || total == max + 1) return;
        long assigned = max;
        while (true) {
            var batch = new ArrayList<Vertex>();
            try (ResultSet rs = db.query("sql", "select from " + T_UTTERANCE + " where denseId is null limit 2000")) {
                while (rs.hasNext()) batch.add(vertexOf(rs.next()));
            }
            if (batch.isEmpty()) return;
            final long base = assigned;
            db.transaction(() -> {
                for (int i = 0; i < batch.size(); i++)
                    batch.get(i).modify().set("denseId", (int) (base + 1 + i)).save();
            });
            assigned += batch.size();
        }
    }

    /** Idempotent schema step: create only what the reopened store is missing. */
    private static void property(com.arcadedb.schema.DocumentType type, String name, Type kind) {
        if (!type.getPropertyNames().contains(name)) type.createProperty(name, kind);
    }

    private void indexHash(String typeName, String... properties) {
        index(Schema.INDEX_TYPE.HASH, true, typeName, properties);
    }

    /** Idempotent index creation: reopening an existing store finds an equivalent definition. */
    private void index(Schema.INDEX_TYPE kind, boolean unique, String typeName, String... properties) {
        try {
            db.getSchema().createTypeIndex(kind, unique, typeName, properties);
        } catch (com.arcadedb.exception.EquivalentIndexException equivalent) {
            // Reopen on an existing store: the index already provides exactly this definition.
        }
    }

    private VertexType vertexType(String name) {
        return db.getSchema().getOrCreateVertexType(name);
    }

    public Path directory() {
        return directory;
    }

    /** Embedded database handle for the evidence/graph subsystems and same-package tests. */
    public Database database() {
        return db;
    }

    /** Durable detail of one utterance by dense id (indexed lookup, no scan). */
    public UtteranceDetail utteranceByDenseId(long denseId) {
        long t0 = System.nanoTime();
        try (ResultSet rs = db.query("sql", "select from " + T_UTTERANCE + " where denseId = :d limit 1", denseKey(denseId))) {
            if (!rs.hasNext()) return null;
            Vertex v = vertexOf(rs.next());
            int count = (int) num(v, "tokenCount");
            byte[] ids = (byte[]) v.get("tokenIds");
            byte[] offsets = (byte[]) v.get("tokenOffsets");
            Object dense = v.get("denseId");
            return new UtteranceDetail(str(v, "surface"), str(v, "split"), str(v, "tokenizerIdentity"),
                dense == null ? -1 : ((Number) dense).longValue(),
                TokenSeq.decodeIds(ids, count), TokenSeq.decodeOffsets(offsets, count));
        } finally {
            recordDb("lookup.utterance-by-dense", t0, 1);
        }
    }

    // ------------------------------------------------------------------ imports

    /** Imports a chat ZIP archive (retained {@link ConversationArchive} semantics and caps). */
    public TextImport importArchive(Path archive, Split split, Consumer<TextProgress> progress) throws IOException {
        Path snapshot = Files.createTempFile("dumbmachine-archive-", ".zip");
        try {
            Files.copy(archive, snapshot, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            String digest = SourceSnapshot.sha256(snapshot);
            var messages = new ArrayList<ConversationArchive.Message>();
            ConversationArchive.read(snapshot, messages::add);
            return ingestMessages(archive.getFileName().toString(), messages, digest, split, "ARCHIVE", progress);
        } finally {
            Files.deleteIfExists(snapshot);
        }
    }

    /** Imports a role-delimited UTF-8 transcript (retained parsing semantics). */
    public TextImport importTranscript(Path file, Split split, Consumer<TextProgress> progress) throws IOException {
        String name = file.getFileName() == null ? "transcript" : file.getFileName().toString();
        List<ConversationArchive.Message> messages = TranscriptImport.parse(name, file);
        String digest = transcriptHash(name, messages);
        return ingestMessages(name, messages, digest, split, "TRANSCRIPT", progress);
    }

    /** Imports plain UTF-8 text: one utterance per nonblank line, verbatim (no normalization). */
    public TextImport importTextFile(Path file, Split split, Consumer<TextProgress> progress) throws IOException {
        String name = file.getFileName() == null ? "text" : file.getFileName().toString();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<ConversationArchive.Message> messages = new ArrayList<>();
        int ordinal = 0;
        for (String raw : lines) {
            if (messages.isEmpty() && ordinal == 0 && raw.startsWith("\uFEFF")) raw = raw.substring(1);
            ordinal++;
            String surface = raw.strip();
            if (surface.isEmpty()) continue;
            if (surface.length() > MAX_SURFACE) continue;
            messages.add(new ConversationArchive.Message(name, "text", String.valueOf(messages.size() + 1), "text", surface));
        }
        if (messages.isEmpty()) throw new IOException("No importable nonblank text lines in " + file);
        String digest = transcriptHash(name, messages);
        return ingestMessages(name, messages, digest, split, "TEXT", progress);
    }

    /** Imports a local source-folder snapshot: exact bytes per file, detected encoding, reversible
     *  line spans, secret-file exclusion, VCS/build-dir skipping and bounded size (V3 semantics).
     *  Folder snapshots are byte/span material only; they never create utterances or tokens. */
    public FolderImport importFolder(Path root, Consumer<FolderProgress> progress) throws IOException {
        if (!Files.isDirectory(root)) throw new IOException("Not a folder: " + root);
        TreeMap<String, Path> files = new TreeMap<>();
        var reasons = new LinkedHashMap<String, String>();
        walk(root, files, reasons);
        if (files.isEmpty() && reasons.isEmpty()) throw new IOException("No importable source files in " + root);
        String digest = folderManifest(root, files);
        String name = root.getFileName() == null ? "folder" : root.getFileName().toString();

        SourceLookup existing = findSourceByDigest(digest);
        if (existing != null && existing.complete())
            return new FolderImport(existing.rid(), name, true,
                new FolderProgress(0, 0, secretCount(reasons), reasons.size(), false));

        String sourceRid = createSource(name, "FOLDER", Split.TRAIN.name(), digest);
        long[] stats = new long[3]; // files, bytes, truncated
        int imported = 0;
        var batch = new ArrayList<Map.Entry<String, Path>>(BATCH_FILES);
        for (var entry : files.entrySet()) {
            if (Thread.currentThread().isInterrupted()) {
                markSourceFailure(sourceRid, new ImportCancelled());
                throw new ImportCancelled();
            }
            if (imported >= FOLDER_COUNT_MAX) { stats[2] = 1; break; }
            batch.add(entry);
            if (batch.size() == BATCH_FILES || batch.size() == files.size() - imported) {
                long[] batchResult = importFileBatch(sourceRid, batch);
                imported += batch.size();
                stats[0] += batchResult[0];
                stats[1] += batchResult[1];
                if (batchResult[2] == 1) stats[2] = 1;
                batch.clear();
                progress.accept(new FolderProgress(stats[0], stats[1], secretCount(reasons), reasons.size(), stats[2] == 1));
                if (stats[2] == 1) break;
            }
        }
        finalizeSource(sourceRid, stats[0]);
        return new FolderImport(sourceRid, name, false,
            new FolderProgress(stats[0], stats[1], secretCount(reasons), reasons.size(), stats[2] == 1));
    }

    // ------------------------------------------------------------------ shared text ingestion

    private TextImport ingestMessages(String name, List<ConversationArchive.Message> messages, String digest,
                                      Split split, String kind, Consumer<TextProgress> progress) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Source name required");
        if (messages.isEmpty()) throw new IllegalArgumentException("No messages to import");

        SourceLookup existing = findSourceByDigest(digest);
        String sourceRid;
        int resumeFrom;
        if (existing != null) {
            if (existing.complete()) {
                if (!existing.split().equals(split.name()))
                    throw new IllegalStateException("Identical " + kind.toLowerCase(Locale.ROOT)
                        + " already belongs to another split (" + existing.split() + " vs " + split + "): " + name);
                return new TextImport(existing.rid(), name, true, new TextProgress(0, 0, 0, 0));
            }
            // Incomplete prior attempt: nothing was committed, so the requested split/kind apply.
            sourceRid = existing.rid();
            resumeFrom = (int) Math.min(existing.messagesDone(), messages.size());
            if (!existing.split().equals(split.name()))
                db.transaction(() -> db.command("sql",
                    "update " + T_SOURCE + " set split = :s, kind = :k, name = :n, failure = '' where @rid = :rid",
                    Map.of("s", split.name(), "k", kind, "n", name, "rid", rid(sourceRid))));
        } else {
            sourceRid = createSource(name, kind, split.name(), digest);
            resumeFrom = 0;
        }

        HfTokenizer tokenizer = HfTokenizer.shared();
        recordTokenizerIdentity(tokenizer.identity());
        long[] counters = new long[4]; // items, duplicates, utterancesSeen, newUtterances
        long denseBase = maxDenseId() + 1; // fixed for the whole import: ids stay unique across batches/resumes
        long denseAssigned = 0;
        int batchStart = resumeFrom;
        while (batchStart < messages.size()) {
            if (Thread.currentThread().isInterrupted()) {
                markSourceFailure(sourceRid, new ImportCancelled());
                throw new ImportCancelled();
            }
            int batchEnd = Math.min(messages.size(), batchStart + BATCH_MESSAGES);
            final int from = batchStart, to = batchEnd;
            BatchDeltas deltas = new BatchDeltas();
            deltas.denseBase = denseBase + denseAssigned;
            try {
                db.transaction(() -> {
                    for (int i = from; i < to; i++)
                        ingestMessage(sourceRid, i, messages.get(i), split, tokenizer, counters, deltas);
                    bumpAggregate("totalOccurrences", to - from);
                    bumpAggregate("totalUtterances", deltas.newUtterances);
                    bumpAggregate("totalTokens", deltas.tokens);
                    bumpAggregate("trainUtterances", deltas.trainUtterances);
                    // Per-source tallies persist WITH the batch: interrupted imports leave
                    // truthful partials, never zeros.
                    db.command("sql", "update " + T_SOURCE + " set messagesDone = :done, items = :done,"
                            + " utterances = utterances + :seen, duplicates = duplicates + :dups where @rid = :rid",
                        Map.of("done", (long) to, "seen", deltas.utterancesSeen,
                            "dups", deltas.dupMessages, "rid", rid(sourceRid)));
                });
            } catch (RuntimeException failure) {
                markSourceFailure(sourceRid, failure);
                throw failure;
            }
            denseAssigned += deltas.denseSeq;
            batchStart = batchEnd;
            progress.accept(new TextProgress(batchEnd, counters[1], counters[2], counters[3]));
        }
        finalizeSource(sourceRid);
        return new TextImport(sourceRid, name, false,
            new TextProgress(counters[0], counters[1], counters[2], counters[3]));
    }

    /** One message inside the current batch transaction: content identity, occurrence provenance,
     *  utterance interning with HF tokenization and Says edges. Aggregate deltas accumulate in
     *  {@code deltas} and flush once per batch. */
    private void ingestMessage(String sourceRid, int position, ConversationArchive.Message message, Split split,
                               HfTokenizer tokenizer, long[] counters, BatchDeltas deltas) {
        counters[0]++;
        String normalized = message.text().replace("\r\n", "\n").replace('\r', '\n').strip();
        String messageDigest = sha(normalized);
        RID messageId = findMessage(message.role(), messageDigest, split);
        if (messageId == null) {
            MutableVertex row = db.newVertex(T_MESSAGE)
                .set("role", message.role()).set("digest", messageDigest).set("split", split.name())
                .set("text", message.text()).save();
            messageId = row.getIdentity();
            int utterancePosition = 0;
            Vertex from = row;
            for (String surface : Utterances.fromMessage(message.text())) {
                RID utteranceRid = internUtterance(surface, split, tokenizer, deltas);
                if (utteranceRid != null) {
                    if (internUtteranceCreatedLast) counters[3]++;
                    counters[2]++;
                    deltas.utterancesSeen++;
                    from.newEdge(E_SAYS, utteranceRid.getRecord().asVertex(), "position", utterancePosition++);
                }
            }
        } else {
            counters[1]++;
            deltas.dupMessages++;
        }
        MutableVertex occurrence = db.newVertex(T_OCCURRENCE)
            .set("sourceId", rid(sourceRid)).set("ordinal", (long) position)
            .set("role", message.role()).set("entry", message.entry())
            .set("conversation", message.conversation()).set("externalId", message.id())
            .set("messageId", messageId);
        occurrence.save();
    }

    /** Per-batch aggregate deltas, flushed as single updates (never per-utterance SQL).
     *  denseSeq accumulates across the whole import; {@code denseBase} is fixed at import start
     *  from the durable max dense id, so ids are unique and dense even across resumes. */
    private static final class BatchDeltas {
        long denseBase;
        long denseSeq;
        long newUtterances;
        long tokens;
        long trainUtterances;
        long utterancesSeen;
        long dupMessages;
    }

    /** True after {@link #internUtterance} created a new row (dedup returns false). */
    private boolean internUtteranceCreatedLast;

    /** Utterance interning: exact-surface digest dedup, cross-split rejection, HF token sequence
     *  persistence and TRAIN-domain dense id assignment. Returns the utterance RID, or null when
     *  the surface is out of bounds (empty or over the cap). */
    private RID internUtterance(String surface, Split split, HfTokenizer tokenizer, BatchDeltas deltas) {
        internUtteranceCreatedLast = false;
        if (surface.isEmpty() || surface.length() > MAX_SURFACE) return null;
        String digest = sha(surface);
        RID existing = lookupByKey(T_UTTERANCE, "digest", digest);
        if (existing != null) {
            String prior = existing.getRecord().asVertex().get("split").toString();
            if (!prior.equals(split.name()))
                throw new IllegalStateException("Cross-split duplicate utterance (" + split + " vs " + prior
                    + "); import rejected: " + preview(surface));
            return existing;
        }
        List<HfTokenizer.Token> tokens = tokenizer.encode(surface);
        TokenSeq.Sequence sequence = TokenSeq.encode(tokens);
        MutableVertex row = db.newVertex(T_UTTERANCE)
            .set("surface", surface).set("digest", digest).set("split", split.name())
            .set("charLength", surface.length())
            .set("tokenCount", tokens.size())
            .set("tokenIds", sequence.ids())
            .set("tokenOffsets", sequence.offsets())
            .set("tokenizerIdentity", tokenizer.identity());
        // Dense ids are universal (every split): the browse pane orders by the unique denseId
        // index, so a row without one would be invisible to index-ordered pagination.
        row.set("denseId", (int) (deltas.denseBase + deltas.denseSeq++));
        if (split == Split.TRAIN) deltas.trainUtterances++;
        row.save();
        deltas.newUtterances++;
        deltas.tokens += tokens.size();
        internUtteranceCreatedLast = true;
        return row.getIdentity();
    }

    // ------------------------------------------------------------------ folder helpers

    /** Returns [filesImported, bytes, truncatedFlag]. */
    private long[] importFileBatch(String sourceRid, List<Map.Entry<String, Path>> batch) {
        long[] result = new long[3];
        db.transaction(() -> {
            for (var entry : batch) {
                Path path = entry.getValue();
                byte[] bytes;
                try {
                    if (Files.size(path) > FOLDER_FILE_MAX) continue;
                    bytes = Files.readAllBytes(path);
                } catch (IOException e) {
                    continue; // unreadable at snapshot time: skipped, never fabricated
                }
                if (result[1] + bytes.length > FOLDER_TOTAL_MAX) { result[2] = 1; break; }
                result[1] += bytes.length;
                SourceSnapshot.Decoded decoded = SourceSnapshot.decode(bytes);
                MutableDocument file = db.newDocument(T_SOURCEFILE)
                    .set("sourceId", rid(sourceRid)).set("relPath", entry.getKey())
                    .set("digest", sha(bytes)).set("size", (long) bytes.length)
                    .set("encoding", decoded.label()).set("bytes", bytes).save();
                registerSpans(file.getIdentity(), decoded);
                result[0]++;
            }
        });
        return result;
    }

    /** Reversible segmentation registration (V3 parity): contiguous exact line spans, whole-file
     *  span for unsupported encodings, explicit BOM span. */
    private void registerSpans(Identifiable fileId, SourceSnapshot.Decoded decoded) {
        if (!decoded.strict()) {
            if (decoded.text().isEmpty()) return;
            span(fileId, 0, decoded.text().getBytes(decoded.charset()).length, decoded.text());
            return;
        }
        int bom = decoded.bom() ? (decoded.label().endsWith("-BOM") ? 3 : (decoded.label().contains("UTF-16") ? 2 : 0)) : 0;
        if (bom > 0 && !decoded.text().isEmpty()) span(fileId, 0, bom, "\uFEFF");
        byte[] body = decoded.text().getBytes(decoded.charset());
        for (long[] range : SourceSnapshot.lineRanges(decoded.text(), decoded.charset())) {
            long start = range[0] + bom, end = range[1] + bom;
            if (start == end) continue;
            String surface = new String(java.util.Arrays.copyOfRange(body, (int) (start - bom), (int) (end - bom)), decoded.charset());
            span(fileId, start, end, surface);
        }
    }

    private void span(Identifiable fileId, long start, long end, String surface) {
        db.newDocument(T_FILESPAN)
            .set("fileId", fileId).set("startOffset", start).set("endOffset", end).set("surface", surface).save();
    }

    private void walk(Path dir, TreeMap<String, Path> files, LinkedHashMap<String, String> reasons) throws IOException {
        Files.walkFileTree(dir, new java.nio.file.SimpleFileVisitor<>() {
            @Override public java.nio.file.FileVisitResult preVisitDirectory(Path d, java.nio.file.attribute.BasicFileAttributes attrs) {
                String name = d.getFileName() == null ? "" : d.getFileName().toString();
                if (!dir.equals(d) && SKIP_DIRS.contains(name.toLowerCase(Locale.ROOT)))
                    return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                return java.nio.file.FileVisitResult.CONTINUE;
            }
            @Override public java.nio.file.FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes attrs) {
                String rel = dir.relativize(f).toString().replace('\\', '/');
                if (SourceSnapshot.isSecret(f.getFileName().toString())) {
                    reasons.put(rel, "secret");
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
                if (files.size() + reasons.size() >= FOLDER_COUNT_MAX) {
                    reasons.put(rel, "limit");
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
                files.putIfAbsent(rel, f);
                return java.nio.file.FileVisitResult.CONTINUE;
            }
        });
    }

    private static String folderManifest(Path root, TreeMap<String, Path> files) throws IOException {
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            for (var entry : files.entrySet()) {
                md.update(entry.getKey().getBytes(StandardCharsets.UTF_8));
                md.update((byte) 0);
                md.update(sha(Files.readAllBytes(entry.getValue())).getBytes(StandardCharsets.US_ASCII));
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String transcriptHash(String name, List<ConversationArchive.Message> messages) {
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            md.update(name.getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            for (var m : messages) {
                md.update(m.role().getBytes(StandardCharsets.UTF_8));
                md.update((byte) 0);
                md.update(m.text().replace("\r\n", "\n").replace('\r', '\n').strip().getBytes(StandardCharsets.UTF_8));
                md.update((byte) 0);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int secretCount(Map<String, String> reasons) {
        return (int) reasons.values().stream().filter("secret"::equals).count();
    }

    // ------------------------------------------------------------------ reading

    public CorpusSummary summary() {
        ensureMeta();
        long bytes = -1;
        try (var stream = Files.walk(directory)) {
            bytes = stream.mapToLong(p -> {
                try { return Files.size(p); } catch (IOException e) { return 0; }
            }).sum();
        } catch (IOException ignored) {
        }
        return new CorpusSummary(
            db.countType(T_SOURCE, true),
            aggregate("totalOccurrences"),
            aggregate("totalUtterances"),
            aggregate("trainUtterances"),
            aggregate("totalTokens"),
            bytes,
            metaValue("tokenizerIdentity", ""),
            SCHEMA_VERSION);
    }

    public List<SourceRow> sources(int limit, int offset) {
        var out = new ArrayList<SourceRow>();
        try (ResultSet rs = db.query("sql", "select from " + T_SOURCE + " order by @rid skip :skip limit :limit", offset, limit)) {
            while (rs.hasNext()) {
                Result result = rs.next();
                Vertex v = vertexOf(result);
                out.add(new SourceRow(v.getIdentity().toString(), str(v, "name"), str(v, "kind"), str(v, "split"),
                    str(v, "digest"), num(v, "items"), num(v, "utterances"), num(v, "duplicates"),
                    Boolean.TRUE.equals(v.get("complete")), str(v, "failure")));
            }
        }
        return List.copyOf(out);
    }

    /** Sources with durable per-source tallies. Message-kind sources written by code that did not
     *  persist counters (all show items=0) are recomputed ONCE from durable provenance — indexed
     *  occurrence counts for items, the Says-edge traversal for utterances seen — and written
     *  back, so the table never lies about an already-imported store. */
    public List<SourceRow> sourcesWithStats(int limit, int offset) {
        List<SourceRow> rows = new ArrayList<>(sources(limit, offset));
        for (int i = 0; i < rows.size(); i++) {
            SourceRow row = rows.get(i);
            if (row.items() != 0 || "FOLDER".equals(row.kind())) continue;
            long occurrences = countOccurrences(row.rid());
            if (occurrences == 0) continue; // nothing durably attributable: keep as-is
            long utterances = countUtterancesViaSays(row.rid());
            long duplicates = row.duplicates();
            db.transaction(() -> db.command("sql",
                "update " + T_SOURCE + " set items = :i, utterances = :u where @rid = :rid",
                Map.of("i", occurrences, "u", utterances, "rid", rid(row.rid()))));
            rows.set(i, new SourceRow(row.rid(), row.name(), row.kind(), row.split(), row.digest(),
                occurrences, utterances, duplicates, row.complete(), row.failure()));
        }
        return List.copyOf(rows);
    }

    /** Indexed count of one source's occurrence provenance rows. */
    private long countOccurrences(String sourceRid) {
        try (ResultSet rs = db.query("sql", "select count() as c from " + T_OCCURRENCE + " where sourceId = :s",
            rid(sourceRid))) {
            return rs.hasNext() ? ((Number) rs.next().getProperty("c")).longValue() : 0;
        }
    }

    /** Utterances reachable from one source's messages over durable Says edges (a shared interned
     *  message counts once per occurrence, matching the import-time utterancesSeen tally). Uses
     *  the out('Says') function form: the out_Says property projection returns nothing in this
     *  ArcadeDB build even for committed edges (measured). */
    private long countUtterancesViaSays(String sourceRid) {
        try (ResultSet rs = db.query("sql", "select count() as c from (select expand(out('Says')) from"
            + " (select expand(messageId) from " + T_OCCURRENCE + " where sourceId = :s))", rid(sourceRid))) {
            return rs.hasNext() ? ((Number) rs.next().getProperty("c")).longValue() : 0;
        }
    }

    /** Bounded utterance pagination by KEYSET on the unique denseId index: {@code denseId > :after
     *  order by denseId asc limit} is a pure index seek — measured plan FETCH FROM INDEX
     *  Utterance[denseId], 1–10 ms deep-page on 120k rows — while the former
     *  {@code order by denseId asc skip} merged a full bucket scan with a full index scan before
     *  skipping (measured 136–349 ms deep-page and growing; the owner's 701 recurring full-type
     *  scans). dense ids are universal and ≥ 0, so afterDenseId = -1 means "from the start".
     *  Rows carry their split label: DEV/TEST rows are browsable here and MUST be filtered by
     *  split (not by denseId sign) wherever the TRAIN domain is required. */
    public List<UtteranceRow> utterancesAfter(long afterDenseId, int limit) {
        var out = new ArrayList<UtteranceRow>();
        long t0 = System.nanoTime();
        try (ResultSet rs = db.query("sql", "select from " + T_UTTERANCE
                + " where denseId > :after order by denseId asc limit :limit",
                Map.of("after", denseKey(afterDenseId), "limit", limit))) {
            while (rs.hasNext()) {
                Vertex v = vertexOf(rs.next());
                Object dense = v.get("denseId");
                out.add(new UtteranceRow(v.getIdentity().toString(), dense == null ? -1 : ((Number) dense).longValue(),
                    str(v, "split"), str(v, "surface"), (int) num(v, "charLength"), (int) num(v, "tokenCount")));
            }
        }
        recordDb("page.utterances", t0, out.size());
        return List.copyOf(out);
    }

    /** Index-ordered batch of FULL utterance records — ids, offsets and surface in ONE read per
     *  row (the postings build and mining anchors formerly paged light rows and then re-fetched
     *  every detail by RID, doubling reads). Same keyset semantics as {@link #utterancesAfter}. */
    public List<UtteranceDetail> utteranceDetailsAfter(long afterDenseId, int limit) {
        var out = new ArrayList<UtteranceDetail>();
        long t0 = System.nanoTime();
        try (ResultSet rs = db.query("sql", "select from " + T_UTTERANCE
                + " where denseId > :after order by denseId asc limit :limit",
                Map.of("after", denseKey(afterDenseId), "limit", limit))) {
            while (rs.hasNext()) {
                Vertex v = vertexOf(rs.next());
                int count = (int) num(v, "tokenCount");
                byte[] ids = (byte[]) v.get("tokenIds");
                byte[] offsets = (byte[]) v.get("tokenOffsets");
                Object dense = v.get("denseId");
                out.add(new UtteranceDetail(str(v, "surface"), str(v, "split"), str(v, "tokenizerIdentity"),
                    dense == null ? -1 : ((Number) dense).longValue(),
                    TokenSeq.decodeIds(ids, count), TokenSeq.decodeOffsets(offsets, count)));
            }
        }
        recordDb("page.utterance-details", t0, out.size());
        return List.copyOf(out);
    }

    /** denseId binds as the stored INTEGER type; a positional long can defeat index key matching. */
    private static int denseKey(long denseId) {
        return (int) Math.max(-1, Math.min(denseId, Integer.MAX_VALUE));
    }

    /** Ordered occurrences of one source (provenance rows, bounded pagination). */
    public List<OccurrenceRow> occurrencesOfSource(String sourceRid, int limit, int offset) {
        var out = new ArrayList<OccurrenceRow>();
        try (ResultSet rs = db.query("sql", "select from " + T_OCCURRENCE + " where sourceId = :s order by ordinal asc skip :skip limit :limit",
            rid(sourceRid), offset, limit)) {
            while (rs.hasNext()) {
                Result result = rs.next();
                Vertex v = vertexOf(result);
                Object messageId = v.get("messageId");
                String text = "";
                if (messageId == null && v.get("text") != null) text = v.get("text").toString();
                else if (messageId != null) text = ((RID) messageId).getRecord().asDocument().get("text").toString();
                out.add(new OccurrenceRow(num(v, "ordinal"), str(v, "role"), str(v, "entry"), str(v, "conversation"),
                    str(v, "externalId"), messageId == null ? null : messageId.toString(), text));
            }
        }
        return List.copyOf(out);
    }

    /** Exact durable tokenization of one utterance (no re-tokenization): ids, offsets, surface. */
    public UtteranceDetail utteranceDetail(String utteranceRid) {
        Vertex v = rid(utteranceRid).getRecord().asVertex();
        int count = (int) num(v, "tokenCount");
        byte[] ids = (byte[]) v.get("tokenIds");
        byte[] offsets = (byte[]) v.get("tokenOffsets");
        Object dense = v.get("denseId");
        return new UtteranceDetail(str(v, "surface"), str(v, "split"), str(v, "tokenizerIdentity"),
            dense == null ? -1 : ((Number) dense).longValue(),
            TokenSeq.decodeIds(ids, count), TokenSeq.decodeOffsets(offsets, count));
    }

    // ------------------------------------------------------------------ artifacts

    /** Atomically publishes one durable artifact generation (single-document replace; partial
     *  outputs never become visible). */
    public void putArtifact(String key, byte[] payload) {
        db.transaction(() -> {
            RID existing = lookupByKey(T_ARTIFACT, "key", key);
            if (existing != null) {
                com.arcadedb.database.Document v = existing.getRecord().asDocument();
                v.modify().set("payload", payload).set("revision", num(v, "revision") + 1).save();
            } else {
                db.newDocument(T_ARTIFACT).set("key", key).set("revision", 1L).set("payload", payload).save();
            }
        });
    }

    public byte[] artifact(String key) {
        RID existing = lookupByKey(T_ARTIFACT, "key", key);
        return existing == null ? null : (byte[]) existing.getRecord().asDocument().get("payload");
    }

    public long artifactRevision(String key) {
        RID existing = lookupByKey(T_ARTIFACT, "key", key);
        return existing == null ? -1 : num(existing.getRecord().asDocument(), "revision");
    }

    // ------------------------------------------------------------------ internals

    private String createSource(String name, String kind, String split, String digest) {
        var holder = new Object() { RID rid; };
        db.transaction(() -> {
            MutableVertex source = db.newVertex(T_SOURCE)
                .set("name", name).set("kind", kind).set("split", split)
                .set("digest", digest).set("complete", false).set("failure", "")
                .set("items", 0L).set("utterances", 0L).set("duplicates", 0L).set("messagesDone", 0L).save();
            holder.rid = source.getIdentity();
        });
        return holder.rid.toString();
    }

    private void finalizeSource(String sourceRid) {
        db.transaction(() -> db.command("sql",
            "update " + T_SOURCE + " set complete = :c, failure = :f where @rid = :rid",
            Map.of("c", true, "f", "", "rid", rid(sourceRid))));
    }

    /** Folder sources persist their durable item tally at completion (files are their items). */
    private void finalizeSource(String sourceRid, long items) {
        db.transaction(() -> db.command("sql",
            "update " + T_SOURCE + " set complete = :c, failure = :f, items = :i where @rid = :rid",
            Map.of("c", true, "f", "", "i", items, "rid", rid(sourceRid))));
    }

    private void markSourceFailure(String sourceRid, RuntimeException failure) {
        try {
            String reason = truncate(String.valueOf(failure.getMessage() != null ? failure.getMessage() : failure), 512);
            db.transaction(() -> db.command("sql",
                "update " + T_SOURCE + " set complete = false, failure = :f where @rid = :rid",
                Map.of("f", reason, "rid", rid(sourceRid))));
        } catch (RuntimeException ignored) {
            // failure recording must never mask the original error
        }
    }

    private SourceLookup findSourceByDigest(String digest) {
        try (ResultSet rs = db.query("sql", "select from " + T_SOURCE + " where digest = :d limit 1", digest)) {
            if (!rs.hasNext()) return null;
            Vertex v = vertexOf(rs.next());
            return new SourceLookup(v.getIdentity().toString(), Boolean.TRUE.equals(v.get("complete")),
                num(v, "messagesDone"), str(v, "split"));
        }
    }

    /** Message content identity lookup; throws on a cross-split duplicate (V3 parity: the import
     *  rolls back rather than silently sharing content identity across splits). */
    private RID findMessage(String role, String digest, Split split) {
        try (ResultSet rs = db.query("sql", "select from " + T_MESSAGE + " where role = :r and digest = :d limit 1", role, digest)) {
            if (!rs.hasNext()) return null;
            RID rid = ridOf(rs.next());
            String prior = str(rid.getRecord().asVertex(), "split");
            if (!prior.equals(split.name()))
                throw new IllegalStateException("Message overlaps another corpus split (" + prior + " vs " + split
                    + "); import rejected, message digest " + truncate(digest, 16));
            return rid;
        }
    }

    private RID lookupByKey(String type, String property, String key) {
        try (ResultSet rs = db.query("sql", "select from " + type + " where " + property + " = :k limit 1", key)) {
            return rs.hasNext() ? ridOf(rs.next()) : null;
        }
    }

    /** DB access attribution (REAL_CORPUS_RECOVERY P0): aggregated shape counters + wall micros
     *  in live telemetry (one counter pair per query shape — high-frequency work is aggregated,
     *  never one event per call) plus a durable slow-query exemplar above 50 ms. Library scan
     *  warnings are attributed through the SLF4J capture and the op.span active on this thread. */
    private void recordDb(String shape, long t0, int rows) {
        long micros = (System.nanoTime() - t0) / 1000;
        LiveTelemetry.count("db." + shape);
        LiveTelemetry.count("db." + shape + ".micros", micros);
        if (micros > 50_000)
            SessionTelemetry.event("db.slow", Map.of("shape", shape, "micros", micros, "rows", rows));
    }

    private long incrementTrainCounter() {
        ensureMeta();
        try (ResultSet rs = db.query("sql", "select trainUtterances from " + T_META + " where singleton = 1")) {
            long current = rs.hasNext() ? ((Number) rs.next().getProperty("trainUtterances")).longValue() : 0;
            db.command("sql", "update " + T_META + " set trainUtterances = :v where singleton = 1", current + 1);
            return current;
        }
    }

    /** Bumps a maintained aggregate inside the caller's transaction (absolute read-modify-write;
     *  embedded single-writer imports make this consistent). */
    /** Records the tokenizer identity in corpus metadata once (dependency key for cached
     *  artifacts: token sequences from different identities never mix). */
    private void recordTokenizerIdentity(String identity) {
        if (identity.equals(metaValue("tokenizerIdentity", ""))) return;
        executeIfIdleOrUpdate("update " + T_META + " set tokenizerIdentity = :v where singleton = 1", identity);
    }

    private void executeIfIdleOrUpdate(String command, String value) {
        if (db.isTransactionActive())
            db.command("sql", command, Map.of("v", value));
        else
            db.transaction(() -> db.command("sql", command, Map.of("v", value)));
    }

    private void bumpAggregate(String field, long delta) {
        if (delta == 0) return;
        ensureMeta();
        db.command("sql", "update " + T_META + " set " + field + " = :v where singleton = 1", aggregate(field) + delta);
    }

    private long aggregate(String field) {
        ensureMeta();
        try (ResultSet rs = db.query("sql", "select " + field + " from " + T_META + " where singleton = 1")) {
            return rs.hasNext() ? ((Number) rs.next().getProperty(field)).longValue() : 0;
        }
    }

    /** Highest assigned dense id (index-backed max; -1 when the store has no utterances). */
    private long maxDenseId() {
        try (ResultSet rs = db.query("sql", "select max(denseId) as m from " + T_UTTERANCE)) {
            if (!rs.hasNext()) return -1;
            Object max = rs.next().getProperty("m");
            return max == null ? -1 : ((Number) max).longValue();
        }
    }

    private String metaValue(String field, String fallback) {
        ensureMeta();
        try (ResultSet rs = db.query("sql", "select " + field + " from " + T_META + " where singleton = 1")) {
            return rs.hasNext() ? Objects.toString(rs.next().getProperty(field), fallback) : fallback;
        }
    }

    private void ensureMeta() {
        try (ResultSet rs = db.query("sql", "select from " + T_META + " where singleton = 1")) {
            if (rs.hasNext()) return;
        }
        Database.TransactionScope create = () -> db.newDocument(T_META).set("singleton", 1).set("schemaVersion", SCHEMA_VERSION)
            .set("trainUtterances", 0L).set("totalUtterances", 0L)
            .set("totalOccurrences", 0L).set("totalTokens", 0L)
            .set("tokenizerIdentity", "").save();
        // Record creation requires an active transaction; callers may or may not be inside one.
        if (db.isTransactionActive()) create.execute();
        else db.transaction(create);
    }

    private RID rid(String ridText) {
        return new RID(ridText);
    }

    private static RID ridOf(Result result) {
        return result.getIdentity().orElseThrow(() -> new NoSuchElementException("Result without identity"));
    }

    private static Vertex vertexOf(Result result) {
        return ridOf(result).getRecord().asVertex();
    }

    private static String str(Vertex v, String property) {
        Object value = v.get(property);
        return value == null ? "" : value.toString();
    }

    private static long num(com.arcadedb.database.Document d, String property) {
        Object value = d.get(property);
        return value instanceof Number n ? n.longValue() : 0;
    }

    private static String preview(String surface) {
        return surface.substring(0, Math.min(80, surface.length()));
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String sha(byte[] bytes) { return SourceSnapshot.sha256(bytes); }
    private static String sha(String text) { return SourceSnapshot.sha256(text); }

    @Override public void close() {
        db.close();
    }
}
