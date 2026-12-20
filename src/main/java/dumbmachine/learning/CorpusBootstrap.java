package dumbmachine.learning;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Cold-start bootstrap for a fresh (invalidated) active learning context (INTEGRATION_COMPLETION
 * §2.A), rebuilt for real-corpus scale (REAL_CORPUS_ACCEPTANCE P0). After a reset the context has
 * no installed grammar and no prepopulated evidence — it must derive its fragment/query substrate
 * from ordinary imported TRAIN corpus material, the same way the reference {@code queries/
 * selector.py} builds token-position one-hole queries.
 *
 * <p><b>Bounded incremental materialization (no repeated full-corpus traversal).</b> For every
 * processed TRAIN sentence it collects the token-leaf {@code fragments} as the fragment candidate
 * pool, creates one exact one-hole substitution {@link QueryStore}-shaped query per token position
 * (byte-exact UTF-8 hole spans), and seeds <b>original-hole PROVENANCE VALID</b> evidence for each
 * query's own hole material (zero oracle calls). Progress is checkpointed durably in
 * {@code dm_v2_bootstrap} per (context, criterion, oracle identity): each {@link #materialize}
 * call processes at most {@code maxSentences} further sentences and/or stops after
 * {@code maxMillis}, resuming from the checkpoint's last sentence id. An exhausted keyset marks the
 * pass complete; further calls are a no-op (never a re-scan). Callers interleave further corpus
 * coverage with acquisition and rule learning instead of requiring the whole corpus up front.
 *
 * <p><b>Bulk/read efficiency.</b> One keyset sentence query plus one index-backed token-join per
 * window (no per-token SQL roundtrips), prepared statements reused across the window, and ALL of a
 * window's inserts plus its checkpoint advance commit in ONE transaction — never a per-item
 * transaction boundary. The checkpoint moves only after durable settlement.
 *
 * <p><b>Honesty.</b> New vs already-existing queries are counted separately (INSERT OR IGNORE
 * outcome), sentences with incomplete token registrations are counted as skipped, and
 * {@link Stats} reports exactly what this call scanned/created/reused/skipped. Pause is honored at
 * window boundaries only, so a paused bootstrap never leaves a half-committed window.
 *
 * <p><b>Fragment identity correction.</b> Token-leaf fragments are resolved structurally
 * ({@code fragments.structural_key = 't:' || sentence_tokens.token_id}) instead of assuming the
 * token id equals the fragment id — the old accidental fresh-database id-lockstep assumption.
 */
public final class CorpusBootstrap {
    /** Criterion used for corpus-derived queries (matches the sweep/rule-task default). */
    public static final String CRITERION = "dm-v2-fragment";

    /** Default sentences materialized per coordinator cycle (the incremental extension budget). */
    public static final int DEFAULT_WINDOW_SENTENCES = 8_000;
    /** Default wall-clock bound for one materialize call (keeps cycles responsive). */
    public static final long DEFAULT_WINDOW_MILLIS = 15_000L;
    /** Sentences per keyset window (bounds memory and one transaction's write size). */
    private static final int WINDOW_SENTENCES = 2_000;

    public record Stats(long lastSentenceId, int scanned, int newQueries, int existingQueries,
                        int provenance, int skipped, boolean complete) {}

    public record Result(int sentences, int queries, int fragments, int provenance){}

    private final Connection c;
    public CorpusBootstrap(Connection c){this.c=c;}

    /** Unbounded compatibility entry point (tests, tiny corpora, explicit full passes): materialize
     *  the whole remaining corpus without pause. Production callers use {@link #materialize}. */
    public Result bootstrap(String contextKey, String oracleVersion) throws SQLException {
        Stats s = materialize(contextKey, oracleVersion, Integer.MAX_VALUE, Long.MAX_VALUE, () -> false, null);
        return new Result(s.scanned(), s.newQueries() + s.existingQueries(), countTokenFragments(), s.provenance());
    }

    /** Bounded incremental pass: at most {@code maxSentences} further TRAIN sentences, stopping
     *  after {@code maxMillis} milliseconds, honoring {@code pause} at window boundaries. Progress
     *  (when non-null) is notified after every committed window. */
    public Stats materialize(String contextKey, String oracleVersion, int maxSentences, long maxMillis,
                             BooleanSupplier pause, Consumer<Stats> progress) throws SQLException {
        if (contextKey == null || contextKey.isBlank()) throw new IllegalArgumentException("Context key required");
        if (oracleVersion == null || oracleVersion.isBlank()) throw new IllegalArgumentException("Oracle version required");
        if (maxSentences < 1) throw new IllegalArgumentException("maxSentences must be >= 1");
        Checkpoint cp = checkpoint(contextKey, oracleVersion);
        if (cp.complete()) return new Stats(cp.lastSentenceId(), 0, 0, 0, 0, 0, true);
        long deadline = System.currentTimeMillis() + maxMillis;
        long last = cp.lastSentenceId();
        int scanned = 0, newQueries = 0, existingQueries = 0, provenance = 0, skipped = 0;
        while (scanned < maxSentences && !pause.getAsBoolean() && !Thread.currentThread().isInterrupted()) {
            Window w = readWindow(last);
            if (w.surfaces.isEmpty()) { // keyset exhausted — the corpus is fully materialized
                Sql.update(c, """
                    UPDATE dm_v2_bootstrap SET complete=1, updated_at=CURRENT_TIMESTAMP
                    WHERE context_key=? AND criterion=? AND oracle_version=?
                    """, contextKey, CRITERION, oracleVersion);
                return new Stats(last, scanned, newQueries, existingQueries, provenance, skipped, true);
            }
            int[] touched = commitWindow(contextKey, oracleVersion, w); // {new,existing,provenance,skipped}
            scanned += w.surfaces.size();
            newQueries += touched[0]; existingQueries += touched[1];
            provenance += touched[2]; skipped += touched[3];
            last = w.lastSentenceId();
            if (progress != null) progress.accept(new Stats(last, scanned, newQueries, existingQueries, provenance, skipped, false));
            if (scanned >= maxSentences || System.currentTimeMillis() >= deadline) break;
        }
        return new Stats(last, scanned, newQueries, existingQueries, provenance, skipped, false);
    }

    // ---- checkpoint persistence ----
    private record Checkpoint(long lastSentenceId, boolean complete) {}
    private Checkpoint checkpoint(String contextKey, String oracleVersion) throws SQLException {
        try (var p = Sql.prepare(c, """
                SELECT last_sentence_id, complete FROM dm_v2_bootstrap
                WHERE context_key=? AND criterion=? AND oracle_version=?
                """, contextKey, CRITERION, oracleVersion); var r = p.executeQuery()) {
            if (!r.next()) return new Checkpoint(0, false);
            return new Checkpoint(r.getLong(1), r.getInt(2) == 1);
        }
    }

    // ---- window read (bulk, index-backed) ----
    private record Window(long lastSentenceId, LinkedHashMap<Long,String> surfaces,
                          Map<Long,List<Integer>> positions, Map<Long,List<Long>> frags,
                          Map<Long,String> fragMaterial) {}

    private Window readWindow(long afterSentenceId) throws SQLException {
        var surfaces = new LinkedHashMap<Long,String>();
        long lastId = afterSentenceId;
        try (var p = Sql.prepare(c, "SELECT id, surface FROM sentences WHERE split='TRAIN' AND id>? ORDER BY id LIMIT ?",
                afterSentenceId, WINDOW_SENTENCES); var r = p.executeQuery()) {
            while (r.next()) { surfaces.put(r.getLong(1), r.getString(2)); lastId = r.getLong(1); }
        }
        var positionsBySentence = new HashMap<Long,List<Integer>>();
        var fragsBySentence = new HashMap<Long,List<Long>>();
        var fragMaterial = new HashMap<Long,String>();
        if (!surfaces.isEmpty()) {
            // Token-leaf fragments join STRUCTURALLY on 't:'||token_id (never assume id equality),
            // restricted to the window's sentence-id range over the sentence_tokens primary key.
            try (var p = Sql.prepare(c, """
                    SELECT st.sentence_id, st.position, f.id, f.surface
                    FROM sentence_tokens st
                    JOIN fragments f ON f.structural_key = 't:' || st.token_id
                    WHERE st.sentence_id > ? AND st.sentence_id <= ?
                    ORDER BY st.sentence_id, st.position
                    """, afterSentenceId, lastId); var r = p.executeQuery()) {
                while (r.next()) {
                    long sid = r.getLong(1);
                    positionsBySentence.computeIfAbsent(sid, k -> new ArrayList<>()).add(r.getInt(2));
                    fragsBySentence.computeIfAbsent(sid, k -> new ArrayList<>()).add(r.getLong(3));
                    fragMaterial.put(r.getLong(3), r.getString(4));
                }
            }
        }
        return new Window(lastId, surfaces, positionsBySentence, fragsBySentence, fragMaterial);
    }

    /** Materialize one window: all inserts + the checkpoint advance in ONE transaction.
     *  Returns {newQueries, existingQueries, provenanceInserted, skippedSentences}. */
    private int[] commitWindow(String contextKey, String oracleVersion, Window w) throws SQLException {
        int[] t = new int[4];
        Sql.transaction(c, () -> {
            try (var insQ = c.prepareStatement("""
                    INSERT OR IGNORE INTO dm_v2_queries(context_key,kind,origin_type,origin_id,hole_start,hole_end,slot_min,slot_max,criterion,oracle_version)
                    VALUES(?,'candidate','SENTENCE',?,?,?,1,8,?,?)
                    """);
                 var selQ = c.prepareStatement("""
                    SELECT id FROM dm_v2_queries WHERE context_key=? AND origin_type='SENTENCE' AND origin_id=?
                    AND hole_start=? AND hole_end=? AND criterion=? AND oracle_version=?
                    """);
                 var insObs = c.prepareStatement("""
                    INSERT INTO dm_v2_observations(query_id,fragment_id,context_key,judgment,source,oracle,oracle_version,rendered,cached)
                    VALUES(?,?,?,'VALID','PROVENANCE',?,?,?,0)
                    ON CONFLICT(context_key, query_id, fragment_id) DO NOTHING
                    """)) {
                for (var e : w.surfaces.entrySet()) {
                    long sid = e.getKey();
                    String surface = e.getValue();
                    List<int[]> spans = Tokenizer.tokenByteSpans(surface);
                    List<Long> tokenFrags = w.frags.get(sid);
                    List<Integer> positions = w.positions.get(sid);
                    if (tokenFrags == null || positions == null || tokenFrags.size() != spans.size()
                            || positions.size() != spans.size()) { t[3]++; continue; } // incomplete tokens; skip honestly
                    byte[] origin = surface.getBytes(StandardCharsets.UTF_8);
                    Sql.countStatement(spans.size() * 2); // aggregate bulk insert/select attempts
                    for (int i = 0; i < spans.size(); i++) {
                        int holeStart = spans.get(i)[0], holeEnd = spans.get(i)[1];
                        insQ.setObject(1, contextKey); insQ.setObject(2, sid);
                        insQ.setInt(3, holeStart); insQ.setInt(4, holeEnd);
                        insQ.setObject(5, CRITERION); insQ.setObject(6, oracleVersion);
                        int inserted = insQ.executeUpdate();
                        if (inserted == 1) t[0]++; else t[1]++;
                        long qid;
                        selQ.setObject(1, contextKey); selQ.setObject(2, sid);
                        selQ.setInt(3, holeStart); selQ.setInt(4, holeEnd);
                        selQ.setObject(5, CRITERION); selQ.setObject(6, oracleVersion);
                        try (var r = selQ.executeQuery()) { r.next(); qid = r.getLong(1); }
                        // Original-hole provenance: the fragment's exact material IS the hole's bytes
                        // (byte-for-byte, matching QueryStore.isProvenance semantics).
                        long holeFrag = tokenFrags.get(i);
                        String material = w.fragMaterial.get(holeFrag);
                        if (material != null && holeEnd > holeStart && holeEnd <= origin.length
                                && Arrays.equals(Arrays.copyOfRange(origin, holeStart, holeEnd),
                                                 material.getBytes(StandardCharsets.UTF_8))) {
                            insObs.setLong(1, qid); insObs.setLong(2, holeFrag); insObs.setObject(3, contextKey);
                            insObs.setObject(4, oracleVersion); insObs.setObject(5, oracleVersion);
                            insObs.setObject(6, surface);
                            if (insObs.executeUpdate() == 1) t[2]++;
                        }
                    }
                }
            }
            Sql.update(c, """
                INSERT INTO dm_v2_bootstrap(context_key,criterion,oracle_version,last_sentence_id,sentences_scanned,
                    queries_created,queries_existing,provenance_seeded,skipped_sentences,complete,updated_at)
                VALUES(?,?,?,?,?,?,?,?,?,0,CURRENT_TIMESTAMP)
                ON CONFLICT(context_key,criterion,oracle_version) DO UPDATE SET
                    last_sentence_id=excluded.last_sentence_id,
                    sentences_scanned=sentences_scanned+excluded.sentences_scanned,
                    queries_created=queries_created+excluded.queries_created,
                    queries_existing=queries_existing+excluded.queries_existing,
                    provenance_seeded=provenance_seeded+excluded.provenance_seeded,
                    skipped_sentences=skipped_sentences+excluded.skipped_sentences,
                    updated_at=CURRENT_TIMESTAMP
                """, contextKey, CRITERION, oracleVersion, w.lastSentenceId(), w.surfaces.size(),
                t[0], t[1], t[2], t[3]);
            return null;
        });
        return t;
    }

    private int countTokenFragments() throws SQLException {
        return (int) Sql.number(c, """
            SELECT COUNT(DISTINCT f.id) FROM sentence_tokens st
            JOIN fragments f ON f.structural_key='t:'||st.token_id
            JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'
            """);
    }
}
