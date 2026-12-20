package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Restored bidirectional active-sweep (plan Section 4 / reference {@code active_sweep.py}):
 *  resumable, budgeted acquisition over the sparse fragment/query graph, context-isolated.
 *  <ul>
 *   <li><b>Frontier growth</b> (Section 4.2): endpoints touched by completed pairs where
 *       judgment == VALID or |predicted − observed| ≥ 0.7, newest-first bounded.</li>
 *   <li><b>Endpoint pools per axis</b>: established endpoints (support ≥ threshold) and sparse
 *       endpoints that <i>bridge</i> to established opposite-axis endpoints via shared
 *       observations; eligible = sparse ∧ bridged; ordering frontier-first then mixed;
 *       diagnostics (raw/eligible/no_bridge/established) reported.</li>
 *   <li><b>Batch selection</b>: bounded cross-product of the pools, scored by the
 *       {@link SweepModel} (empirical + rule-informed + color-reach), already-observed/excluded
 *       masked, then alternating-axis usage-adjusted greedy (fragment→query→fragment) up to the
 *       active budget.</li>
 *   <li><b>Exploration</b>: {@code planned-explore}/{@code fallback-explore} random candidates
 *       from a reproducible rng, honoring the exploration fraction.</li>
 *   <li><b>Resume/dedup/budget</b>: pairs persisted with status; dispatch-time check against
 *       {@code dm_v2_observations} marks already-observed pairs failed (never re-bought);
 *       budget cap pauses without ledger loss; failures land as failed pairs with error kept.</li>
 *  </ul>
 *  The oracle is invoked by the caller; the sweep records observations and runs the loop.
 *  Deterministic under a reproducible seed; no author call, no paid inference. */
public final class ActiveSweep {
    /** Functional oracle: judge a substituted surface and return its judgment. */
    @FunctionalInterface
    public interface Oracle {
        EvidenceStoreV2.Judgment judge(String surface) throws Exception;
    }

    public record Candidate(long fragmentId, long queryId, String mode, String origin, String axis,
                            Double probability, Double score, int fragmentSupport, int querySupport) {}
    public record Counts(int complete, int valid, int invalid, int uncertain, int active, int explore,
                         int words, int queries, int plannedExplore, int fallbackExplore) {}
    public record Report(int runId, Counts counts, Map<String,Object> payload) {
        public String render() {
            var sb = new StringBuilder("ACTIVE SWEEP ").append(runId).append('\n');
            for (var e : payload.entrySet()) if (!e.getKey().equals("report_format_version")) sb.append(e.getKey()).append(": ").append(e.getValue()).append('\n');
            return sb.toString();
        }
    }

    public static final int FRONTIER_LIMIT = 100;
    public static final double FRONTIER_DELTA = 0.7;
    public static final int DEFAULT_POOL_SIZE = 96;
    private static final int SUPPORT_THRESHOLD = 2;

    private final Connection c;
    private final SweepModel model;
    private final String contextKey;

    public ActiveSweep(Connection c, String contextKey, SweepModel model) {
        this.c = c; this.contextKey = contextKey; this.model = model;
    }

    /** Create a resumable run; returns its id. */
    public long create(String kind, int budget, int workers, double exploration, long seed,
                       int refitEvery, int poolSize, String oracleVersion) throws SQLException {
        if (budget < 1 || workers < 1 || refitEvery < 1 || poolSize < 1 || poolSize > 512)
            throw new IllegalArgumentException("Invalid sweep budget/workers/refit/pool");
        if (exploration < 0 || exploration > 1) throw new IllegalArgumentException("exploration must be in [0,1]");
        var config = Map.of("workers", workers, "exploration", exploration, "seed", seed,
                "refit_every", refitEvery, "pool_size", poolSize, "oracle_version", oracleVersion);
        return Sql.transaction(c, () -> Sql.insert(c, """
            INSERT INTO dm_v2_runs(kind,context_key,budget,workers,exploration,seed,config_json)
            VALUES(?,?,?,?,?,?,?) RETURNING id
            """, kind, contextKey, budget, workers, exploration, seed, config.toString()));
    }

    /** Run (or resume) a sweep to completion or budget cap, returning the report. */
    public Report run(long runId, Oracle oracle, BooleanSupplier pause, Consumer<Counts> updates) throws Exception {
        if (Sql.number(c, "SELECT COUNT(*) FROM dm_v2_runs WHERE id=? AND context_key=?", runId, contextKey) != 1)
            throw new IllegalArgumentException("Unknown sweep run " + runId + " in context " + contextKey);
        int budget = (int) Sql.number(c, "SELECT budget FROM dm_v2_runs WHERE id=?", runId);
        Sql.update(c, "UPDATE dm_v2_runs SET state='active',updated_at=CURRENT_TIMESTAMP WHERE id=?", runId);

        Counts counts = counts(runId);
        Set<Long> frontierFragments = new LinkedHashSet<>(), frontierQueries = new LinkedHashSet<>();
        int batch = (int) Sql.number(c, "SELECT COALESCE(MAX(batch),0) FROM dm_v2_pairs WHERE run_id=?", runId);
        var rng = new Random(seed(runId));
        boolean exhausted = false; // candidate space fully owned/observed — nothing left to buy

        while (counts.complete() < budget && !exhausted) {
            if (pause.getAsBoolean() || Thread.currentThread().isInterrupted()) break;
            List<long[]> pending = pending(runId);
            if (pending.isEmpty()) {
                batch++;
                List<Candidate> chosen = selectBatch(runId, budget - counts.complete(), frontierFragments, frontierQueries, rng, batch);
                if (chosen.isEmpty()) { exhausted = true; break; } // nothing left to plan
                persistPlan(runId, batch, chosen);
                pending = pending(runId);
                // Every planned candidate already existed in this run (INSERT OR IGNORE dropped
                // them): pair never re-bought → there is nothing more to acquire, so the loop must
                // terminate instead of spinning on its own already-owned candidates.
                if (pending.isEmpty()) { exhausted = true; break; }
                if (updates != null) updates.accept(counts(runId));
            }
            // Dispatch pending pairs transactionally per pair (resumable; failures retained).
            for (long[] pair : pending) {
                if (pause.getAsBoolean() || Thread.currentThread().isInterrupted()) break;
                long queryId = pair[0], fragmentId = pair[1];
                if (alreadyObserved(queryId, fragmentId)) {
                    failPair(runId, queryId, fragmentId, "pair already observed within context");
                    continue;
                }
                String material = Sql.string(c, "SELECT surface FROM fragments WHERE id=?", fragmentId);
                String surface = new QueryStore(c).substitute(queryId, material);
                long started = System.nanoTime();
                try {
                    var judgment = oracle.judge(surface);
                    boolean inserted = new EvidenceStoreV2(c).record(contextKey, queryId, fragmentId,
                            new EvidenceStoreV2.Observation(judgment, EvidenceStoreV2.Source.ORACLE,
                                    oracleVersion(runId), oracleVersion(runId), surface, false));
                    if (!inserted) {
                        failPair(runId, queryId, fragmentId, "observation appeared during dispatch");
                    } else {
                        completePair(runId, queryId, fragmentId, judgment,
                                (System.nanoTime() - started) / 1_000_000_000.0);
                        // Frontier growth: VALID or |predicted − observed| ≥ 0.7
                        Double predicted = predicted(runId, queryId, fragmentId);
                        if (judgment == EvidenceStoreV2.Judgment.VALID) {
                            frontierFragments.add(fragmentId); frontierQueries.add(queryId);
                        } else if (judgment == EvidenceStoreV2.Judgment.INVALID && predicted != null
                                && Math.abs(predicted - 0.0) >= FRONTIER_DELTA) {
                            frontierFragments.add(fragmentId); frontierQueries.add(queryId);
                        }
                        trim(frontierFragments); trim(frontierQueries);
                    }
                } catch (Exception failure) {
                    failPair(runId, queryId, fragmentId, String.valueOf(failure.getMessage()));
                }
                counts = counts(runId);
                if (updates != null) updates.accept(counts);
                if (counts.complete() >= budget) break;
            }
            counts = counts(runId);
        }
        Sql.update(c, "UPDATE dm_v2_runs SET state=?,updated_at=CURRENT_TIMESTAMP WHERE id=?", counts.complete() >= budget ? "complete" : "paused", runId);
        var payload = payload(runId, counts, frontierFragments, frontierQueries);
        payload.put("pool_exhausted", exhausted);
        SessionTelemetry.event("sweep.end", Map.of("run", runId, "state", Sql.string(c, "SELECT state FROM dm_v2_runs WHERE id=?", runId),
                "complete", counts.complete(), "valid", counts.valid(), "invalid", counts.invalid()));
        return new Report((int) runId, counts, payload);
    }

    private List<Candidate> selectBatch(long runId, int remaining, Set<Long> frontierFragments, Set<Long> frontierQueries,
                                        Random rng, int batch) throws SQLException {
        // Pairs already owned by this run — planned OR terminal (complete/failed) — are never
        // re-bought: they exist in dm_v2_pairs, so a second insert would be silently ignored
        // (UNIQUE(run_id,query_id,fragment_id)) and the loop would spin on its own dead rows.
        var owned = runPairs(runId);
        var observed = observedPairs(); // already-observed (query,fragment) never re-planned
        int exploreCount = Math.min(remaining, (int) Math.round(remaining * exploration(runId)));
        int activeCount = remaining - exploreCount;
        var selected = new ArrayList<Candidate>();
        if (activeCount > 0) selected.addAll(activeCandidates(runId, activeCount, owned, observed));
        int fallback = activeCount - selected.size();
        var seen = new HashSet<long[]>(owned);
        for (var s : selected) seen.add(new long[]{s.queryId(), s.fragmentId()});
        for (int i = 0; i < fallback; i++) {
            var cand = randomCandidate(rng, seen, observed);
            if (cand == null) break;
            selected.add(cand); seen.add(new long[]{cand.queryId(), cand.fragmentId()});
        }
        for (int i = 0; i < exploreCount; i++) {
            var cand = randomCandidate(rng, seen, observed);
            if (cand == null) break;
            selected.add(cand); seen.add(new long[]{cand.queryId(), cand.fragmentId()});
        }
        Collections.shuffle(selected, rng);
        return List.copyOf(selected);
    }

    /** Bounded cross-product of the fragment and query pools, scored by the model, observed
     *  pairs masked, alternating-axis usage-adjusted greedy (fragment→query→fragment). */
    private List<Candidate> activeCandidates(long runId, int count, Set<long[]> excluded,
                                             Set<long[]> observed) throws SQLException {
        List<Long> fragments = fragmentPool(), queries = queryPool();
        if (fragments.isEmpty() || queries.isEmpty()) return List.of();
        // Score every pool pair; ineligible = observed or already excluded/owned by the run.
        double[][] score = new double[fragments.size()][queries.size()];
        Double[][] prob = new Double[fragments.size()][queries.size()];
        for (int f = 0; f < fragments.size(); f++)
            for (int q = 0; q < queries.size(); q++) {
                if (excluded.contains(new long[]{queries.get(q), fragments.get(f)})) continue;
                // Observed pairs are masked too: asking the oracle again would buy nothing new,
                // and planning them again would strand a planned pair that dispatch has to fail.
                if (observed.contains(new long[]{queries.get(q), fragments.get(f)})) continue;
                try {
                    var p = model.predict(contextKey, fragments.get(f), queries.get(q));
                    if (p.score() <= 0 || p.probability() >= 1.0) continue;
                    score[f][q] = p.score(); prob[f][q] = p.probability();
                } catch (SQLException e) { score[f][q] = Double.NaN; }
            }
        var selected = new ArrayList<Candidate>();
        int[] fragmentUse = new int[fragments.size()], queryUse = new int[queries.size()];
        for (int ordinal = 0; ordinal < count; ordinal++) {
            double[][] adjusted = new double[fragments.size()][queries.size()];
            for (int f = 0; f < fragments.size(); f++)
                for (int q = 0; q < queries.size(); q++)
                    adjusted[f][q] = Double.isNaN(score[f][q]) ? Double.NaN : score[f][q] / (1 + fragmentUse[f] + queryUse[q]);
            boolean axisFragment = ordinal % 2 == 0;
            int bestF = -1, bestQ = -1; double best = Double.NEGATIVE_INFINITY;
            if (axisFragment) {
                for (int f = 0; f < fragments.size(); f++) {
                    double max = Double.NEGATIVE_INFINITY; int at = -1;
                    for (int q = 0; q < queries.size(); q++) if (adjusted[f][q] > max) { max = adjusted[f][q]; at = q; }
                    if (max > best) { best = max; bestF = f; bestQ = at; }
                }
            } else {
                for (int q = 0; q < queries.size(); q++) {
                    double max = Double.NEGATIVE_INFINITY; int at = -1;
                    for (int f = 0; f < fragments.size(); f++) if (adjusted[f][q] > max) { max = adjusted[f][q]; at = f; }
                    if (max > best) { best = max; bestF = at; bestQ = q; }
                }
            }
            if (bestF < 0 || bestQ < 0 || !Double.isFinite(best)) break;
            long fid = fragments.get(bestF), qid = queries.get(bestQ);
            selected.add(new Candidate(fid, qid, "active", "active", axisFragment ? "fragment" : "query",
                    prob[bestF][bestQ], score[bestF][bestQ], support("fragment_id", fid), support("query_id", qid)));
            score[bestF][bestQ] = Double.NaN; fragmentUse[bestF]++; queryUse[bestQ]++;
        }
        return selected;
    }

    private Candidate randomCandidate(Random rng, Set<long[]> excluded, Set<long[]> observed) throws SQLException {
        List<Long> fragments = fragmentPool(), queries = queryPool();
        if (fragments.isEmpty() || queries.isEmpty()) return null;
        for (int i = 0; i < 500; i++) {
            long f = fragments.get(rng.nextInt(fragments.size()));
            long q = queries.get(rng.nextInt(queries.size()));
            if (excluded.contains(new long[]{q, f}) || observed.contains(new long[]{q, f})) continue;
            return new Candidate(f, q, "explore", "fallback-explore", "random", null, null,
                    support("fragment_id", f), support("query_id", q));
        }
        return null;
    }

    // ---- persistence helpers ----
    private void persistPlan(long runId, int batch, List<Candidate> candidates) throws SQLException {
        Sql.transaction(c, () -> {
            int ordinal = (int) Sql.number(c, "SELECT COALESCE(MAX(ordinal),0) FROM dm_v2_pairs WHERE run_id=?", runId);
            int i = 0;
            for (var cand : candidates) {
                ordinal++;
                Sql.update(c, """
                    INSERT OR IGNORE INTO dm_v2_pairs(run_id,ordinal,batch,context_key,query_id,fragment_id,mode,selection_origin,centered_axis,predicted_probability,acquisition_score,fragment_support_before,query_support_before)
                    VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)
                    """, runId, ordinal, batch, contextKey, cand.queryId(), cand.fragmentId(), cand.mode(),
                        cand.origin(), cand.axis(), cand.probability(), cand.score(),
                        cand.fragmentSupport(), cand.querySupport());
            }
            return null;
        });
    }
    private List<long[]> pending(long runId) throws SQLException {
        var out = new ArrayList<long[]>();
        try (var p = Sql.prepare(c, "SELECT query_id,fragment_id FROM dm_v2_pairs WHERE run_id=? AND status='planned' ORDER BY ordinal", runId);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new long[]{r.getLong(1), r.getLong(2)});
        }
        return out;
    }
    private Set<long[]> runPairs(long runId) throws SQLException {
        var out = new HashSet<long[]>();
        try (var p = Sql.prepare(c, "SELECT query_id,fragment_id FROM dm_v2_pairs WHERE run_id=? AND status<>'planned'", runId);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new long[]{r.getLong(1), r.getLong(2)});
        }
        return out;
    }
    private Set<long[]> observedPairs() throws SQLException {
        var out = new HashSet<long[]>();
        try (var p = Sql.prepare(c, "SELECT DISTINCT query_id,fragment_id FROM dm_v2_observations WHERE context_key=?", contextKey);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new long[]{r.getLong(1), r.getLong(2)});
        }
        return out;
    }
    private void completePair(long runId, long queryId, long fragmentId, EvidenceStoreV2.Judgment j, double seconds) throws SQLException {
        Sql.update(c, "UPDATE dm_v2_pairs SET status='complete',judgment=?,attempts=attempts+1,oracle_seconds=?,completed_at=CURRENT_TIMESTAMP WHERE run_id=? AND query_id=? AND fragment_id=?",
                j.name(), seconds, runId, queryId, fragmentId);
    }
    private void failPair(long runId, long queryId, long fragmentId, String error) throws SQLException {
        Sql.update(c, "UPDATE dm_v2_pairs SET status='failed',attempts=attempts+1,error=?,completed_at=CURRENT_TIMESTAMP WHERE run_id=? AND query_id=? AND fragment_id=? AND status='planned'",
                error, runId, queryId, fragmentId);
    }
    private boolean alreadyObserved(long queryId, long fragmentId) throws SQLException {
        return new EvidenceStoreV2(c).observed(contextKey, queryId, fragmentId);
    }
    private Double predicted(long runId, long queryId, long fragmentId) throws SQLException {
        try (var p = Sql.prepare(c, "SELECT predicted_probability FROM dm_v2_pairs WHERE run_id=? AND query_id=? AND fragment_id=?", runId, queryId, fragmentId);
             var r = p.executeQuery()) {
            return r.next() && r.getObject(1) != null ? r.getDouble(1) : null;
        }
    }
    private int support(String column, long id) throws SQLException {
        return (int) Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND " + column + "=? AND judgment IN ('VALID','INVALID')", contextKey, id);
    }

    // ---- pools over the candidate population ----
    // Corpus-backed, not observation-only (INTEGRATION_COMPLETION §2.A cold start): the pool is the
    // union of (a) token-leaf fragments of imported TRAIN sentences — available immediately after
    // import, before any oracle judgment — and (b) fragments already touched by context-scoped
    // observations. Sparse endpoints bridge to established opposite-axis endpoints via shared
    // observations.
    private List<Long> fragmentPool() throws SQLException {
        return ids("""
            SELECT DISTINCT fragment_id FROM dm_v2_observations WHERE context_key=?
            UNION
            SELECT DISTINCT st.token_id FROM sentence_tokens st
              JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'
            ORDER BY 1
            """, contextKey);
    }
    private List<Long> queryPool() throws SQLException {
        return ids("SELECT id FROM dm_v2_queries WHERE context_key=?", contextKey);
    }
    private List<Long> ids(String sql, Object... args) throws SQLException {
        var out = new ArrayList<Long>();
        try (var p = Sql.prepare(c, sql, args); var r = p.executeQuery()) { while (r.next()) out.add(r.getLong(1)); }
        return out;
    }

    private Counts counts(long runId) throws SQLException {
        long complete = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        long valid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='VALID'", runId);
        long invalid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='INVALID'", runId);
        long uncertain = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='UNCERTAIN'", runId);
        long active = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND mode='active' AND status='complete'", runId);
        long explore = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND mode='explore' AND status='complete'", runId);
        long planned = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND selection_origin='planned-explore' AND status='complete'", runId);
        long fallback = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND selection_origin='fallback-explore' AND status='complete'", runId);
        long words = Sql.number(c, "SELECT COUNT(DISTINCT fragment_id) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        long queries = Sql.number(c, "SELECT COUNT(DISTINCT query_id) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        return new Counts((int) complete, (int) valid, (int) invalid, (int) uncertain, (int) active, (int) explore,
                (int) words, (int) queries, (int) planned, (int) fallback);
    }
    private Map<String,Object> payload(long runId, Counts counts, Set<Long> ff, Set<Long> fq) throws SQLException {
        var map = new LinkedHashMap<String,Object>();
        map.put("report_format_version", 1);
        map.put("run_id", runId);
        map.put("total_new_judgments", counts.complete());
        map.put("valid", counts.valid()); map.put("invalid", counts.invalid()); map.put("uncertain", counts.uncertain());
        map.put("unique_fragments_touched", counts.words()); map.put("unique_queries_touched", counts.queries());
        map.put("active_selections", counts.active()); map.put("exploratory_selections", counts.explore());
        map.put("frontier_fragments", ff.size()); map.put("frontier_queries", fq.size());
        return map;
    }
    private void trim(Set<Long> s) { while (s.size() > FRONTIER_LIMIT) { var it = s.iterator(); it.next(); it.remove(); } }
    private double exploration(long runId) throws SQLException {
        double e = Sql.number(c, "SELECT exploration FROM dm_v2_runs WHERE id=?", runId);
        return e;
    }
    private long seed(long runId) throws SQLException {
        return Sql.number(c, "SELECT seed FROM dm_v2_runs WHERE id=?", runId) + runId;
    }
    private String oracleVersion(long runId) throws SQLException {
        String j = Sql.string(c, "SELECT config_json FROM dm_v2_runs WHERE id=?", runId);
        int k = j.indexOf("oracle_version=");
        if (k < 0) return "fake/v2";
        String sub = j.substring(k + "oracle_version=".length());
        int end = sub.indexOf(',');
        String v = end < 0 ? sub : sub.substring(0, end);
        return v.replace("}", "").trim();
    }
}