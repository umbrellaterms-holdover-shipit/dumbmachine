package dumbmachine.learning;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/**
 * Cold-start bootstrap for a fresh (invalidated) active learning context (INTEGRATION_COMPLETION
 * §2.A). After a reset the context has no installed grammar, no prepopulated evidence and no
 * developer-only orchestration — it must derive its fragment/query substrate from ordinary imported
 * TRAIN corpus material, the same way the reference {@code queries/selector.py} builds token-position
 * one-hole queries.
 *
 * <p>For every TRAIN sentence that has registered {@code sentence_tokens} (imported by the normal
 * {@link dumbmachine.corpus.CorpusImporter}), it:
 * <ul>
 *   <li>collects the token-leaf {@code fragments} as the fragment candidate pool;</li>
 *   <li>creates one exact one-hole substitution {@link QueryStore} query per token position
 *       (byte-exact via {@link QueryStore#tokenByteSpan});</li>
 *   <li>seeds <b>original-hole PROVENANCE VALID</b> evidence for each query's own hole material
 *       (the substitution that reproduces the origin sentence exactly), zero oracle calls.</li>
 * </ul>
 * Idempotent: the QueryStore UNIQUE key and EvidenceStoreV2 conflict rules make re-running a no-op,
 * so bootstrap can run lazily whenever the sweep starts and never duplicates or re-buys.
 */
public final class CorpusBootstrap {
    /** Criterion used for corpus-derived queries (matches the sweep/rule-task default). */
    public static final String CRITERION = "dm-v2-fragment";

    public record Result(int sentences, int queries, int fragments, int provenance){}

    private final Connection c;
    public CorpusBootstrap(Connection c){this.c=c;}

    /** Bootstrap the context's fragment/query substrate from imported TRAIN corpus material.
     *  Seeds PROVENANCE VALID evidence for each original hole. Returns row counts (a 0 is normal
     *  when no TRAIN corpus is imported yet). */
    public Result bootstrap(String contextKey, String oracleVersion) throws SQLException {
        if (contextKey == null || contextKey.isBlank()) throw new IllegalArgumentException("Context key required");
        if (oracleVersion == null || oracleVersion.isBlank()) throw new IllegalArgumentException("Oracle version required");
        var qs = new QueryStore(c);
        var store = new EvidenceStoreV2(c);
        var fragmentPool = new LinkedHashSet<Long>();
        int sentences = 0, queries = 0, provenance = 0;
        try (var p = Sql.prepare(c, "SELECT id, surface FROM sentences WHERE split='TRAIN' ORDER BY id");
             var r = p.executeQuery()) {
            while (r.next()) {
                long sid = r.getLong(1);
                String surface = r.getString(2);
                var spans = Tokenizer.tokenByteSpans(surface);
                if (spans.isEmpty()) continue;
                sentences++;
                // Token-leaf fragments of this sentence, by position (CorpusImporter populated
                // sentence_tokens only for TRAIN, and only for brand-new sentences).
                var tokenFrags = new ArrayList<Long>();
                try (var q = Sql.prepare(c, "SELECT token_id FROM sentence_tokens WHERE sentence_id=? ORDER BY position", sid);
                     var rows = q.executeQuery()) {
                    while (rows.next()) {
                        long frag = rows.getLong(1);
                        tokenFrags.add(frag);
                        fragmentPool.add(frag);
                    }
                }
                if (tokenFrags.size() != spans.size()) continue; // tokens registered incompletely; skip the sentence
                for (int i = 0; i < spans.size(); i++) {
                    long qid = qs.create(contextKey, QueryStore.Kind.CANDIDATE, QueryStore.OriginType.SENTENCE, sid,
                            spans.get(i)[0], spans.get(i)[1], 1, 8, CRITERION, oracleVersion);
                    queries++;
                    long holeFrag = tokenFrags.get(i);
                    if (qs.isProvenance(qid, holeFrag)) {
                        boolean inserted = store.record(contextKey, qid, holeFrag,
                                new EvidenceStoreV2.Observation(EvidenceStoreV2.Judgment.VALID,
                                        EvidenceStoreV2.Source.PROVENANCE, oracleVersion, oracleVersion,
                                        qs.substitute(qid, qs.fragmentMaterial(holeFrag)), false));
                        if (inserted) provenance++;
                    }
                }
            }
        }
        return new Result(sentences, queries, fragmentPool.size(), provenance);
    }
}